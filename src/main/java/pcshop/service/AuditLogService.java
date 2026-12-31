package pcshop.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import pcshop.business.security.AuditLog;
import pcshop.business.user.User;
import pcshop.dao.AuditLogDAO;

public class AuditLogService {

    private final AuditLogDAO auditLogDAO = new AuditLogDAO();

    public void log(String action, String severity, User actor, String ipAddress, String targetRef, String detail) {
        Integer actorId = actor != null ? actor.getId() : null;
        String actorName = actor != null
                ? (actor.getFullName() != null && !actor.getFullName().isBlank() ? actor.getFullName() : actor.getEmail())
                : "Khách / Hệ thống";
        auditLogDAO.save(new AuditLog(action, severity, actorId, actorName, ipAddress, targetRef, detail));
    }

    public void logFromRequest(HttpServletRequest req, String action, String severity, String targetRef, String detail) {
        User actor = null;
        if (req != null) {
            HttpSession session = req.getSession(false);
            if (session != null && session.getAttribute("user") instanceof User u) {
                actor = u;
            }
        }
        log(action, severity, actor, extractClientIp(req), targetRef, detail);
    }

    public void logAnonymous(HttpServletRequest req, String action, String severity, String actorName, String targetRef, String detail) {
        auditLogDAO.save(new AuditLog(action, severity, null, actorName, extractClientIp(req), targetRef, detail));
    }

    public static String extractClientIp(HttpServletRequest req) {
        if (req == null) return "unknown";
        String xff = req.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isBlank()) {
            return xff.split(",")[0].trim();
        }
        return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
    }
}
