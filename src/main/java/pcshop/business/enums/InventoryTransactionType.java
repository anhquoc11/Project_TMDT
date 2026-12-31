package pcshop.business.enums;

public enum InventoryTransactionType {
    INITIAL("Khởi tạo", "init"),
    IMPORT("Nhập kho", "import"),
    EXPORT("Xuất kho", "export"),
    ADJUSTMENT("Kiểm kê / Điều chỉnh", "adjust"),
    SALE("Xuất bán (Đơn hàng)", "sale"),
    RETURN("Hoàn kho (Hủy/Trả)", "return");

    private final String displayName;
    private final String cssKey;

    InventoryTransactionType(String displayName, String cssKey) {
        this.displayName = displayName;
        this.cssKey = cssKey;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getCssKey() {
        return cssKey;
    }
}
