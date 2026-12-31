package pcshop.service;

import pcshop.business.user.Customer;
import pcshop.business.user.PasswordResetToken;
import pcshop.business.user.User;
import pcshop.dao.PasswordResetTokenDAO;
import pcshop.dao.UserDAO;
import pcshop.util.MailUtil;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Date;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class AuthService {

    private static final long OTP_EXPIRE_MS = 10L * 60L * 1000L; // 10 phút
    private static final int MIN_PASSWORD_LENGTH = 6;
    private static final String EMAIL_REGEX = "^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$";
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final String PBKDF2_PREFIX = "pbkdf2$";
    private static final int PBKDF2_ITERATIONS = 120_000;
    private static final int PBKDF2_SALT_BYTES = 16;
    private static final int PBKDF2_KEY_BITS = 256;

    // Chống brute-force đăng nhập: tối đa 5 lần sai trong 5 phút
    private static final int MAX_LOGIN_ATTEMPTS = 5;
    private static final long LOCK_DURATION_MS = 5L * 60L * 1000L;
    private static final Map<String, LoginAttempt> FAILED_ATTEMPTS = new ConcurrentHashMap<>();

    private final UserDAO userDAO = new UserDAO();
    private final PasswordResetTokenDAO tokenDAO = new PasswordResetTokenDAO();

    private static class LoginAttempt {
        int count;
        long lockedUntil;
    }

    public User login(String email, String password) throws IllegalArgumentException {
        return login(email, password, "local");
    }

    public User login(String email, String password, String clientIp) throws IllegalArgumentException {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập đầy đủ email và mật khẩu.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        String attemptKey = (clientIp != null ? clientIp : "local") + "|" + normalizedEmail;
        checkNotLocked(attemptKey);

        User user = userDAO.findByEmail(normalizedEmail);
        if (user == null) {
            recordFailure(attemptKey);
            throw new IllegalArgumentException("Email hoặc mật khẩu không đúng.");
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản của bạn đã bị khóa. Vui lòng liên hệ quản trị viên.");
        }

        if (!verifyPassword(password, user.getPassword())) {
            recordFailure(attemptKey);
            throw new IllegalArgumentException("Email hoặc mật khẩu không đúng.");
        }

        FAILED_ATTEMPTS.remove(attemptKey);

        // Tự động nâng cấp hash cũ (SHA-256 / plaintext) lên PBKDF2 salted sau khi đăng nhập thành công
        if (user.getPassword() == null || !user.getPassword().startsWith(PBKDF2_PREFIX)) {
            String upgraded = hashPassword(password);
            userDAO.updatePassword(user.getId(), upgraded);
            user.setPassword(upgraded);
        }

        return user;
    }

    private void checkNotLocked(String key) {
        LoginAttempt attempt = FAILED_ATTEMPTS.get(key);
        if (attempt != null && attempt.lockedUntil > System.currentTimeMillis()) {
            long remainSec = Math.max(1, (attempt.lockedUntil - System.currentTimeMillis()) / 1000);
            long remainMin = (remainSec + 59) / 60;
            throw new IllegalArgumentException(
                    "Tài khoản tạm khóa đăng nhập do nhập sai nhiều lần. Vui lòng thử lại sau khoảng "
                            + remainMin + " phút.");
        }
    }

    private void recordFailure(String key) {
        long now = System.currentTimeMillis();
        FAILED_ATTEMPTS.compute(key, (k, existing) -> {
            if (existing == null || (existing.lockedUntil > 0 && existing.lockedUntil <= now)) {
                LoginAttempt next = new LoginAttempt();
                next.count = 1;
                return next;
            }
            existing.count++;
            if (existing.count >= MAX_LOGIN_ATTEMPTS) {
                existing.lockedUntil = now + LOCK_DURATION_MS;
            }
            return existing;
        });
    }

    public Customer register(String fullName, String email, String phone, String password, String confirmPassword)
            throws IllegalArgumentException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ và tên.");
        }
        if (email == null || email.isBlank() || !email.trim().matches(EMAIL_REGEX)) {
            throw new IllegalArgumentException("Địa chỉ email không hợp lệ.");
        }
        String trimmedPhone = (phone != null) ? phone.trim() : "";
        if (!trimmedPhone.isEmpty() && !trimmedPhone.matches("^[0-9+\\-\\s]{8,15}$")) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        }
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Mật khẩu phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự.");
        }
        if (!password.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        if (userDAO.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("Email này đã được sử dụng.");
        }

        Customer customer = new Customer();
        customer.setFullName(fullName.trim());
        customer.setEmail(normalizedEmail);
        customer.setPhone(trimmedPhone.isEmpty() ? null : trimmedPhone);
        customer.setPassword(hashPassword(password));
        customer.setActive(true);
        customer.setTotalSpent(0.0);
        customer.setRegisteredAt(new Date());

        userDAO.save(customer);
        return customer;
    }

    /**
     * Tạo mã OTP 6 chữ số lưu qua JPA và gửi về email người dùng.
     * @return true nếu gửi email thành công, false nếu lỗi SMTP
     */
    public boolean requestPasswordReset(String email) throws IllegalArgumentException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ email.");
        }

        String normalizedEmail = email.trim().toLowerCase();
        User user = userDAO.findByEmail(normalizedEmail);
        if (user == null) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản với email này.");
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException("Tài khoản của bạn đã bị khóa, không thể đặt lại mật khẩu.");
        }

        // Vô hiệu hóa các mã cũ chưa sử dụng
        tokenDAO.invalidateByEmail(normalizedEmail);

        String otpCode = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));

        PasswordResetToken token = new PasswordResetToken();
        token.setUserId(user.getId());
        token.setEmail(user.getEmail());
        token.setOtpCode(otpCode);
        token.setExpiresAt(new Date(System.currentTimeMillis() + OTP_EXPIRE_MS));
        token.setUsed(false);
        tokenDAO.save(token);

        return MailUtil.sendPasswordResetCode(user.getEmail(), user.getFullName(), otpCode);
    }

    public void resetPassword(String email, String otpCode, String newPassword, String confirmPassword)
            throws IllegalArgumentException {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập địa chỉ email.");
        }
        if (otpCode == null || otpCode.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mã xác nhận OTP.");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }

        PasswordResetToken token = tokenDAO.findValidToken(email.trim(), otpCode.trim());
        if (token == null) {
            throw new IllegalArgumentException("Mã xác nhận không đúng hoặc đã hết hạn.");
        }

        String hashedPassword = hashPassword(newPassword);
        userDAO.updatePassword(token.getUserId(), hashedPassword);
        tokenDAO.markUsed(token.getId());
    }

    public User updateProfile(int userId, String fullName, String phone) throws IllegalArgumentException {
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập họ và tên.");
        }
        String trimmedPhone = (phone != null) ? phone.trim() : "";
        if (!trimmedPhone.isEmpty() && !trimmedPhone.matches("^[0-9+\\-\\s]{8,15}$")) {
            throw new IllegalArgumentException("Số điện thoại không hợp lệ.");
        }

        User updated = userDAO.updateProfile(
                userId,
                fullName.trim(),
                trimmedPhone.isEmpty() ? null : trimmedPhone
        );
        if (updated == null) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản.");
        }
        return updated;
    }

    public void changePassword(int userId, String currentPassword, String newPassword, String confirmPassword)
            throws IllegalArgumentException {
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new IllegalArgumentException("Vui lòng nhập mật khẩu hiện tại.");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("Mật khẩu mới phải có ít nhất " + MIN_PASSWORD_LENGTH + " ký tự.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp.");
        }

        User user = userDAO.findById(userId);
        if (user == null) {
            throw new IllegalArgumentException("Không tìm thấy tài khoản.");
        }
        if (!verifyPassword(currentPassword, user.getPassword())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không đúng.");
        }

        userDAO.updatePassword(userId, hashPassword(newPassword));
    }

    public String hashPassword(String rawPassword) {
        byte[] salt = new byte[PBKDF2_SALT_BYTES];
        SECURE_RANDOM.nextBytes(salt);
        byte[] derived = pbkdf2(rawPassword.toCharArray(), salt, PBKDF2_ITERATIONS, PBKDF2_KEY_BITS);
        HexFormat hex = HexFormat.of();
        return PBKDF2_PREFIX + PBKDF2_ITERATIONS + "$" + hex.formatHex(salt) + "$" + hex.formatHex(derived);
    }

    private byte[] pbkdf2(char[] password, byte[] salt, int iterations, int keyBits) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, keyBits);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            return skf.generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new RuntimeException("Không thể mã hóa mật khẩu.", e);
        }
    }

    private String legacySha256(String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(rawPassword.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Không thể mã hóa mật khẩu.", e);
        }
    }

    private boolean verifyPassword(String rawPassword, String storedPassword) {
        if (storedPassword == null || storedPassword.isEmpty()) {
            return false;
        }
        // 1) Chuẩn mới: PBKDF2WithHmacSHA256 kèm salt ngẫu nhiên
        if (storedPassword.startsWith(PBKDF2_PREFIX)) {
            String[] parts = storedPassword.split("\\$");
            if (parts.length != 4) return false;
            try {
                int iterations = Integer.parseInt(parts[1]);
                HexFormat hex = HexFormat.of();
                byte[] salt = hex.parseHex(parts[2]);
                byte[] expected = hex.parseHex(parts[3]);
                byte[] actual = pbkdf2(rawPassword.toCharArray(), salt, iterations, expected.length * 8);
                return MessageDigest.isEqual(actual, expected);
            } catch (IllegalArgumentException e) {
                return false;
            }
        }
        // 2) Tương thích hash cũ SHA-256 (sẽ tự nâng cấp lên PBKDF2 khi đăng nhập)
        if (storedPassword.length() == 64 && storedPassword.matches("[0-9a-fA-F]{64}")) {
            byte[] hashedBytes = legacySha256(rawPassword).getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(hashedBytes, storedPassword.toLowerCase().getBytes(StandardCharsets.UTF_8));
        }
        // 3) Tương thích dữ liệu mẫu plaintext trong DB (sẽ tự nâng cấp lên PBKDF2 khi đăng nhập)
        byte[] rawBytes = rawPassword.getBytes(StandardCharsets.UTF_8);
        return MessageDigest.isEqual(rawBytes, storedPassword.getBytes(StandardCharsets.UTF_8));
    }
}
