package pcshop.service;

import pcshop.business.pcbuilder.CompatibilityResult;
import pcshop.business.pcbuilder.UserPCConfig;
import pcshop.business.product.PCComponent;
import pcshop.business.product.ProductVariant;
import pcshop.dao.PCConfigDAO;
import pcshop.util.JsonUtil;

import java.text.Normalizer;
import java.util.*;

public class PCBuilderService {

    private final PCConfigDAO pcConfigDAO = new PCConfigDAO();

    public UserPCConfig buildConfig(String configName, String socket, String ramType,
                                    String formFactor, int psuWattage) {
        if (psuWattage < 0) {
            throw new IllegalArgumentException("Công suất nguồn (W) không được âm.");
        }

        UserPCConfig config = new UserPCConfig();
        config.setConfigName(isBlank(configName) ? "PC của tôi" : configName.trim());
        config.setSocket(cleanToNull(socket));
        config.setRamType(cleanToNull(ramType));
        config.setFormFactor(cleanToNull(formFactor));
        config.setPsuWattage(psuWattage);
        return config;
    }

    public UserPCConfig saveConfigForUser(int userId, String configName, String socket,
                                          String ramType, String formFactor, int psuWattage) {
        UserPCConfig incoming = buildConfig(configName, socket, ramType, formFactor, psuWattage);
        UserPCConfig existing = pcConfigDAO.findByUserId(userId);

        if (existing != null) {
            existing.setConfigName(incoming.getConfigName());
            existing.setSocket(incoming.getSocket());
            existing.setRamType(incoming.getRamType());
            existing.setFormFactor(incoming.getFormFactor());
            existing.setPsuWattage(incoming.getPsuWattage());
            return pcConfigDAO.update(existing);
        }

        incoming.setUserId(userId);
        pcConfigDAO.save(incoming);
        return incoming;
    }

    public CompatibilityResult checkCompatibility(PCComponent component, UserPCConfig userConfig) {
        List<String> issues = new ArrayList<>();
        int checkedCount = 0;

        if (userConfig != null && component != null) {
            if (!isBlank(userConfig.getSocket()) && !isBlank(component.getSocket())) {
                checkedCount++;
                if (!userConfig.getSocket().trim().equalsIgnoreCase(component.getSocket().trim())) {
                    issues.add("Khác socket (Máy: " + userConfig.getSocket()
                            + " / Linh kiện: " + component.getSocket() + ")");
                }
            }

            if (!isBlank(userConfig.getRamType()) && !isBlank(component.getRamType())) {
                checkedCount++;
                if (!userConfig.getRamType().trim().equalsIgnoreCase(component.getRamType().trim())) {
                    issues.add("Khác chuẩn RAM (Máy: " + userConfig.getRamType()
                            + " / Linh kiện: " + component.getRamType() + ")");
                }
            }

            if (!isBlank(userConfig.getFormFactor()) && !isBlank(component.getFormFactor())) {
                checkedCount++;
                if (!userConfig.getFormFactor().trim().equalsIgnoreCase(component.getFormFactor().trim())) {
                    issues.add("Khác form factor (Máy: " + userConfig.getFormFactor()
                            + " / Linh kiện: " + component.getFormFactor() + ")");
                }
            }

            if (userConfig.getPsuWattage() > 0 && component.getPowerConsumptionW() > 0) {
                checkedCount++;
                if (component.getPowerConsumptionW() > userConfig.getPsuWattage()) {
                    issues.add("Vượt công suất nguồn (" + component.getPowerConsumptionW()
                            + "W > " + userConfig.getPsuWattage() + "W)");
                }
            }
        }

        boolean compatible = issues.isEmpty();
        if (compatible) {
            if (userConfig == null || !userConfig.hasAnySpec()) {
                issues.add("Chưa nhập thông số máy để kiểm tra");
            } else if (checkedCount > 0) {
                issues.add("Khớp thông số với máy của bạn");
            } else {
                issues.add("Không có xung đột thông số");
            }
        }

        return new CompatibilityResult(component, compatible, issues);
    }

    public List<CompatibilityResult> evaluateComponents(List<PCComponent> components,
                                                        UserPCConfig userConfig,
                                                        String componentTypeFilter,
                                                        boolean onlyCompatible) {
        List<CompatibilityResult> results = new ArrayList<>();
        if (components == null) {
            return results;
        }

        boolean hasTypeFilter = !isBlank(componentTypeFilter);
        boolean hasConfig = userConfig != null && userConfig.hasAnySpec();

        for (PCComponent c : components) {
            if (hasTypeFilter) {
                if (c.getComponentType() == null
                        || !c.getComponentType().trim().equalsIgnoreCase(componentTypeFilter.trim())) {
                    continue;
                }
            }

            CompatibilityResult result = checkCompatibility(c, userConfig);
            if (onlyCompatible && hasConfig && !result.isCompatible()) {
                continue;
            }
            results.add(result);
        }

        return results;
    }

    public List<String> collectDistinctComponentTypes(List<PCComponent> components) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (PCComponent c : components) {
            if (!isBlank(c.getComponentType())) values.add(c.getComponentType().trim());
        }
        return new ArrayList<>(values);
    }

    public List<String> collectDistinctSockets(List<PCComponent> components) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (PCComponent c : components) {
            if (!isBlank(c.getSocket())) values.add(c.getSocket().trim());
        }
        return new ArrayList<>(values);
    }

    public List<String> collectDistinctRamTypes(List<PCComponent> components) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (PCComponent c : components) {
            if (!isBlank(c.getRamType())) values.add(c.getRamType().trim());
        }
        return new ArrayList<>(values);
    }

    public List<String> collectDistinctFormFactors(List<PCComponent> components) {
        Set<String> values = new TreeSet<>(String.CASE_INSENSITIVE_ORDER);
        for (PCComponent c : components) {
            if (!isBlank(c.getFormFactor())) values.add(c.getFormFactor().trim());
        }
        return new ArrayList<>(values);
    }

    public BuildEvaluation evaluateFullBuild(List<PCComponent> selectedComponents, UserPCConfig baseConfig) {
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<String> infos = new ArrayList<>();
        Map<String, PCComponent> bySlot = new LinkedHashMap<>();

        double totalPrice = 0.0;
        int estimatedPowerW = 0;
        int psuWattage = 0;

        if (selectedComponents != null) {
            for (PCComponent comp : selectedComponents) {
                if (comp == null) continue;
                String slot = normalizeSlotKey(comp.getComponentType());
                bySlot.put(slot, comp);

                ProductVariant activeVariant = comp.getFirstActiveVariant();
                if (activeVariant == null || !activeVariant.isInStock()) {
                    errors.add("Linh kiện \"" + comp.getName() + "\" hiện đã hết hàng hoặc ngừng kinh doanh.");
                }
                totalPrice += comp.getPrice();

                if ("psu".equals(slot)) {
                    psuWattage = Math.max(psuWattage, comp.getPowerConsumptionW());
                } else {
                    estimatedPowerW += Math.max(0, comp.getPowerConsumptionW());
                }
            }
        }

        if (psuWattage <= 0 && baseConfig != null && baseConfig.getPsuWattage() > 0) {
            psuWattage = baseConfig.getPsuWattage();
        }

        PCComponent cpu = bySlot.get("cpu");
        PCComponent main = bySlot.get("mainboard");
        PCComponent ram = bySlot.get("ram");
        PCComponent pcCase = bySlot.get("case");

        // 1. CPU <-> Mainboard socket
        if (cpu != null && main != null && !isBlank(cpu.getSocket()) && !isBlank(main.getSocket())) {
            if (!cpu.getSocket().trim().equalsIgnoreCase(main.getSocket().trim())) {
                errors.add("CPU (" + cpu.getSocket() + ") không khớp socket với Mainboard (" + main.getSocket() + ").");
            }
        }

        // 2. Mainboard <-> RAM type
        if (main != null && ram != null && !isBlank(main.getRamType()) && !isBlank(ram.getRamType())) {
            if (!main.getRamType().trim().equalsIgnoreCase(ram.getRamType().trim())) {
                errors.add("Mainboard hỗ trợ " + main.getRamType() + " nhưng RAM đã chọn là " + ram.getRamType() + ".");
            }
        }

        // 3. Mainboard <-> Case form factor
        if (main != null && pcCase != null && !isBlank(main.getFormFactor()) && !isBlank(pcCase.getFormFactor())) {
            if (!caseSupportsMotherboard(pcCase.getFormFactor(), main.getFormFactor())) {
                errors.add("Case chuẩn " + pcCase.getFormFactor() + " có thể không lắp vừa Mainboard " + main.getFormFactor() + ".");
            }
        }

        // 4. PSU wattage vs estimated TDP (base system overhead 75W + 25% headroom)
        int recommendedPsuW = estimatedPowerW > 0
                ? (int) (Math.ceil(((estimatedPowerW + 75) * 1.25) / 50.0) * 50)
                : 0;
        if (psuWattage > 0 && estimatedPowerW > 0) {
            if (psuWattage < estimatedPowerW) {
                errors.add("Nguồn " + psuWattage + "W thấp hơn tổng công suất ước tính (" + estimatedPowerW + "W).");
            } else if (psuWattage < recommendedPsuW) {
                warnings.add("Nguồn " + psuWattage + "W hơi sát tải; khuyến nghị tối thiểu " + recommendedPsuW + "W để chạy ổn định.");
            }
        }

        // 5. Thông tin các bộ phận cơ bản chưa chọn
        List<String> missingCore = new ArrayList<>();
        if (!bySlot.containsKey("cpu")) missingCore.add("CPU");
        if (!bySlot.containsKey("mainboard")) missingCore.add("Mainboard");
        if (!bySlot.containsKey("ram")) missingCore.add("RAM");
        if (!bySlot.containsKey("ssd")) missingCore.add("SSD");
        if (!bySlot.containsKey("psu")) missingCore.add("PSU");
        if (!missingCore.isEmpty() && selectedComponents != null && !selectedComponents.isEmpty()) {
            infos.add("Chưa chọn đủ linh kiện cơ bản: " + String.join(", ", missingCore) + ".");
        }

        // 6. So sánh thêm với thông số nền (nếu user đã lưu)
        if (baseConfig != null && baseConfig.hasAnySpec() && selectedComponents != null) {
            for (PCComponent comp : selectedComponents) {
                CompatibilityResult r = checkCompatibility(comp, baseConfig);
                if (!r.isCompatible()) {
                    for (String issue : r.getMessages()) {
                        String msg = comp.getName() + ": " + issue;
                        if (!errors.contains(msg) && !warnings.contains(msg)) {
                            warnings.add(msg);
                        }
                    }
                }
            }
        }

        boolean compatible = errors.isEmpty();
        return new BuildEvaluation(
                compatible,
                selectedComponents != null ? selectedComponents.size() : 0,
                totalPrice,
                estimatedPowerW,
                recommendedPsuW,
                psuWattage,
                errors,
                warnings,
                infos
        );
    }

    public static String normalizeSlotKey(String rawType) {
        if (rawType == null) return "";
        String normalized = Normalizer.normalize(rawType, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", " ")
                .trim();
        if (normalized.contains("cpu") || normalized.contains("processor")) return "cpu";
        if (normalized.contains("mainboard") || normalized.contains("motherboard") || "main".equals(normalized)) return "mainboard";
        if ("ram".equals(normalized) || normalized.contains("memory")) return "ram";
        if ("vga".equals(normalized) || normalized.contains("gpu") || normalized.contains("graphics")) return "vga";
        if ("ssd".equals(normalized) || normalized.contains("storage") || normalized.contains("nvme")) return "ssd";
        if ("psu".equals(normalized) || normalized.contains("power supply") || normalized.contains("nguon")) return "psu";
        if ("case".equals(normalized) || normalized.contains("chassis") || normalized.contains("vo case")) return "case";
        if (normalized.contains("cooler") || normalized.contains("cooling") || normalized.contains("tan nhiet")) return "cooler";
        return normalized;
    }

    private boolean caseSupportsMotherboard(String caseFf, String boardFf) {
        int caseRank = formFactorRank(caseFf);
        int boardRank = formFactorRank(boardFf);
        if (caseRank == 0 || boardRank == 0) return true;
        return caseRank >= boardRank;
    }

    private int formFactorRank(String ff) {
        String s = ff.trim().toLowerCase(Locale.ROOT);
        if (s.contains("e-atx") || s.contains("eatx") || s.contains("full")) return 4;
        if (s.contains("mini") || s.contains("itx")) return 1;
        if (s.contains("micro") || s.contains("m-atx") || s.contains("matx")) return 2;
        if (s.contains("atx")) return 3;
        return 0;
    }

    public record BuildEvaluation(
            boolean compatible,
            int componentCount,
            double totalPrice,
            int estimatedPowerW,
            int recommendedPsuW,
            int selectedPsuW,
            List<String> errors,
            List<String> warnings,
            List<String> infos
    ) {
        public String toJson() {
            return "{"
                    + "\"compatible\":" + compatible + ","
                    + "\"componentCount\":" + componentCount + ","
                    + "\"totalPrice\":" + Math.round(totalPrice) + ","
                    + "\"estimatedPowerW\":" + estimatedPowerW + ","
                    + "\"recommendedPsuW\":" + recommendedPsuW + ","
                    + "\"selectedPsuW\":" + selectedPsuW + ","
                    + "\"errors\":" + JsonUtil.stringArray(errors) + ","
                    + "\"warnings\":" + JsonUtil.stringArray(warnings) + ","
                    + "\"infos\":" + JsonUtil.stringArray(infos)
                    + "}";
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private String cleanToNull(String value) {
        if (isBlank(value)) return null;
        return value.trim();
    }
}
