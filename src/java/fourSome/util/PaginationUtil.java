package fourSome.util;

import java.util.List;

/**
 * Tính toán phân trang trên danh sách đã được nạp từ JSON.
 * Không thực hiện truy vấn SQL hoặc phân trang ở tầng cơ sở dữ liệu.
 */
public class PaginationUtil {

    private final int currentPage;
    private final int pageSize;
    private final int totalItems;
    private final int totalPages;

    public PaginationUtil(String pageParam, int pageSize, int totalItems) {
        this.pageSize = pageSize > 0 ? pageSize : Constants.DEFAULT_PAGE_SIZE;
        this.totalItems = Math.max(totalItems, 0);
        this.totalPages = Math.max(1, (int) Math.ceil((double) this.totalItems / this.pageSize));
        this.currentPage = clamp(parsePage(pageParam), 1, this.totalPages);
    }

    private static int parsePage(String p) {
        try {
            return Integer.parseInt(p.trim());
        } catch (Exception e) {
            return 1;
        }
    }

    private static int clamp(int v, int min, int max) {
        return Math.max(min, Math.min(v, max));
    }

    /** Vị trí bắt đầu (OFFSET) của trang hiện tại. */
    public int getOffset() { return (currentPage - 1) * pageSize; }

    public int getCurrentPage() { return currentPage; }
    public int getPageSize() { return pageSize; }
    public int getTotalItems() { return totalItems; }
    public int getTotalPages() { return totalPages; }
    public boolean hasPrevious() { return currentPage > 1; }
    public boolean hasNext() { return currentPage < totalPages; }

    /** Cắt danh sách đã tải sẵn thành đúng trang hiện tại (dùng cho danh sách nhỏ, không cần phân trang ở SQL). */
    public <T> List<T> slice(List<T> all) {
        if (all == null) return java.util.Collections.emptyList();
        int from = Math.min(getOffset(), all.size());
        int to = Math.min(from + pageSize, all.size());
        return all.subList(from, to);
    }
}
