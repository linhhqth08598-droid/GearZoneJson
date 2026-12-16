# Báo Cáo Kiểm Thử Phân Hệ `khanhnb08894` — Dự Án `GearZoneJson` (JSON-only)

- **Kho mã nguồn:** `D:\document\GitHub\QLNT_Nhom01\GearZoneJson`
- **Phân hệ kiểm thử:** `khanhnb08894` (18 Servlet, 7 Service, 26 DAO + `PurchaseOrderDetailDTO`, 16 JSP) cùng tầng lọc phân quyền `fourSome.filter.AdminAuthFilter`
- **Kiến trúc lưu trữ:** JSON-only (`JsonTableAccess`, `JsonUnitOfWork`, `GitHubJsonStore`, `ImageStorageService`) — không sử dụng SQL/JDBC cho dữ liệu nghiệp vụ.

---

## 1. Phạm vi rà soát & kiểm thử

Đã kiểm tra trực tiếp mã nguồn các chức năng thuộc `khanhnb08894` trên bản repo `GearZoneJson`:
1. **Trang chủ (`/home`):** `HomeServlet.java` — hiển thị sản phẩm theo danh mục, giá khuyến mãi/coupon, tồn kho khả dụng, tóm tắt thông số.
2. **Tra cứu, lọc & chi tiết sản phẩm (`/product`, `/products`):** `ProductServlet.java`, `ProductService.java`, `SpecService.java`, `PartsDAO.java`, `PartMediaDAO.java` — tìm kiếm từ khóa/SKU, lọc 12 thông số kỹ thuật chuyên sâu, validate số/giá, phân trang, xem chi tiết & media.
3. **So sánh linh kiện (`/compare`):** `CompareServlet.java`, `GameService.java` — so sánh sản phẩm cùng danh mục, tỷ lệ hiệu năng/giá, benchmark FPS cho VGA.
4. **Kiểm tra tương thích (`/api/compatibility`):** `CompatibilityApiServlet.java`, `CompatibilityService.java` — kiểm tra tham số đầu vào, tính công suất ước tính & nguồn đề xuất, đánh giá quy tắc động `matrix_json` (`REQUIREMENT` / `CONFLICT`), ghi `compatibility_conflict_logs`.
5. **Quản trị danh mục, thương hiệu, dòng sản phẩm & linh kiện (`/admin/catalog`, `/admin/products`, `/admin/product-form`, `/api/upload`, `/media/part/*`):** `AdminCatalogServlet.java`, `CatalogService.java`, `BrandsDAO.java`, `CategoriesDAO.java`, `ProductSeriesDAO.java`, `AdminProductServlet.java`, `UploadApiServlet.java`, `MediaServlet.java`.
6. **Quản lý kho, Serial, Đơn nhập (PO) & Trả hàng NCC (`/admin/inventory`, `/admin/inventory-transactions`, `/admin/part-serials`, `/admin/purchase`, `/admin/purchase-detail`, `/admin/supplier`, `/admin/supplier-return`):** `AdminInventoryServlet.java`, `InventoryService.java`, `AdminInventoryTransactionsServlet.java`, `AdminPartSerialsServlet.java`, `AdminPurchaseServlet.java`, `PurchaseOrdersDAO.java`, `AdminPurchaseDetailServlet.java`, `PurchaseOrderDetailsDAO.java`, `PartSerialsDAO.java`, `AdminSupplierServlet.java`, `SuppliersDAO.java`, `AdminPurchaseReturnsServlet.java`, `SupplierService.java`, `SupplierReturnsDAO.java`.
7. **Liên hệ khách hàng (`/contact`):** `ContactServlet.java`, `ContactDAO.java`.

---

## 2. Danh sách lỗi phát hiện qua kiểm thử mã nguồn

### 2.1. Nhóm lỗi nghiêm trọng (Ảnh hưởng phân quyền, bảo mật & toàn vẹn dữ liệu JSON)

1. **Thiếu hàng loạt route `/admin/*` của `khanhnb08894` trong `AdminAuthFilter.AREA` (Gây lỗi HTTP `403` cho tài khoản `STAFF`)**
   - **Vị trí:** `src/java/fourSome/filter/AdminAuthFilter.java` (dòng 48–75 và `matches()` dòng 182).
   - **Thực tế:** `AREA` mới khai báo `/admin/products`, `/admin/purchase`, `/admin/supplier`, `/admin/supplier-return`, `/admin/inventory`, `/admin/game`, trong khi hàm `matches()` chỉ khớp đúng chuỗi hoặc có dấu `/` phía sau. Các route thực tế khác như `/admin/product-form`, `/admin/purchases`, `/admin/purchase-detail`, `/admin/purchase-details`, `/admin/purchase-returns`, `/admin/suppliers`, `/admin/supplier-returns`, `/admin/part-serials`, `/admin/games` chưa có trong `AREA`.
   - **Hệ quả:** Nhân viên (`STAFF` và các vai trò `SALES`, `WAREHOUSE`, `CONSULTANT`, `CSKH`) dù có quyền `INVENTORY_MANAGE` / `PRODUCT_MANAGE` vẫn bị trả về `403` khi mở form thêm linh kiện, chi tiết phiếu nhập, danh sách Serial hoặc sau khi tạo PO (redirect về `/admin/purchases`).

2. **Thiếu kiểm tra vai trò/quyền quản trị tại `UploadApiServlet` (`/api/upload`)**
   - **Vị trí:** `src/java/khanhnb08894/controller/UploadApiServlet.java` (dòng 43–49).
   - **Thực tế:** Endpoint `/api/upload` nằm ngoài `/admin/*` và `doPost()` chỉ kiểm tra `user == null`, chưa kiểm tra vai trò `ADMIN`/`OWNER` hoặc quyền `PRODUCT_MANAGE`.
   - **Hệ quả:** Tài khoản `CUSTOMER` đã đăng nhập vẫn có thể gửi `POST /api/upload` để thêm/đổi ảnh chính (`is_primary = true`) cho sản phẩm trong `part_media.json`.

3. **Mất `series_id` khi cập nhật sản phẩm & thiếu `JsonUnitOfWork` khi ghi `parts` + `spec_*`**
   - **Vị trí:** `src/java/khanhnb08894/dao/PartsDAO.java` (dòng 289–301) và `src/java/khanhnb08894/controller/AdminProductServlet.java` (dòng 289–291, 377–379).
   - **Thực tế:** `AdminProductServlet` có gọi `part.setSeriesId(seriesId)`, nhưng `PartsDAO.update()` không cập nhật thuộc tính `series_id` trên object JSON. Ngoài ra, thao tác lưu/cập nhật `parts` và `syncSpecByCategory()` thực hiện qua nhiều lần ghi riêng lẻ thay vì dùng chung một `JsonUnitOfWork`.
   - **Hệ quả:** Chỉnh sửa dòng sản phẩm trên trang quản trị không được lưu; nếu lưu thông số kỹ thuật gặp lỗi ở giữa, dữ liệu `parts.json` có thể đã thay đổi mà không rollback đồng bộ.

4. **Ghi rời rạc nhiều file JSON khi chốt `RECEIVED` ở `PurchaseOrdersDAO.updateStatus()` & thiếu trường chuẩn khi tạo mới dòng `inventory`**
   - **Vị trí:** `src/java/khanhnb08894/dao/PurchaseOrdersDAO.java` (dòng 8).
   - **Thực tế:** `updateStatus()` gọi `JsonTableAccess.save(...)` riêng cho `inventory`, `inventory_transactions`, và `purchase_orders` thay vì dùng `JsonUnitOfWork`; khi tạo mới `JsonObject` cho `inventory`, chưa khởi tạo `damaged_quantity = 0` và `low_stock_threshold = 5`.
   - **Hệ quả:** Nếu xảy ra lỗi ghi giữa chừng, số lượng tồn kho và lịch sử kho có thể lệch với trạng thái phiếu nhập (`po.status`), dễ dẫn tới cộng lặp nếu thao tác lại.

---

### 2.2. Nhóm lỗi trung bình (Xử lý ngoại lệ, đồng bộ dữ liệu & triển khai)

5. **Trang `/admin/supplier-returns` văng `ServletException` (HTTP 500) khi lọc sai định dạng hoặc khoảng ngày**
   - **Vị trí:** `src/java/khanhnb08894/controller/AdminPurchaseReturnsServlet.java` (dòng 40, 43–48).
   - **Thực tế:** Gọi `LocalDate.parse(dateFrom)` / `LocalDate.parse(dateTo)` trực tiếp không bắt `DateTimeParseException`, và khi `dateFrom.isAfter(dateTo)` thì `throw new ServletException(...)` làm văng trang lỗi 500. Ngoài ra, `defectType` kiểm tra `DEFECTIVE|DAMAGED|WRONG_ITEM|OTHER`, trong khi `SupplierService.normalizeDefectType()` ánh xạ `OTHER` thành `DEFECTIVE` và hỗ trợ `MISSING`.

6. **Lệch trường `imported_at` khi tạo Serial mới qua điều chỉnh kiểm kê tăng (`ADJUSTMENT > 0`)**
   - **Vị trí:** `src/java/khanhnb08894/service/InventoryService.java` (dòng 379–387).
   - **Thực tế:** Khi kiểm kê tăng số lượng kèm Serial mới, object Serial được gán `created_at` và `updated_at`, nhưng thiếu `imported_at` (trường được dùng để sắp xếp và hiển thị ngày nhập kho ở `AdminPartSerialsServlet`).

7. **Loại giao dịch `SERIAL_MARK_DAMAGED` / `SERIAL_RESTORE` chưa có trong bộ lọc và nhãn badge của lịch sử kho**
   - **Vị trí:** `src/java/khanhnb08894/controller/AdminPartSerialsServlet.java` (dòng 447–451) và `src/java/khanhnb08894/controller/AdminInventoryTransactionsServlet.java` (dòng 35–60, 179–187).
   - **Thực tế:** Khi đổi trạng thái Serial hàng loạt tại `/admin/part-serials`, `transaction_type` ghi là `SERIAL_MARK_DAMAGED` hoặc `SERIAL_RESTORE`, nhưng `AdminInventoryTransactionsServlet` chưa liệt kê 2 loại này trong `typeOptions` và `badgeForType()` (sẽ rơi vào `"Khác"`).

8. **Ngưỡng cảnh báo sắp hết hàng gán cứng `30` thay vì dùng `low_stock_threshold` của từng dòng tồn kho**
   - **Vị trí:** `src/java/khanhnb08894/service/InventoryService.java` (dòng 435–447) và `src/java/khanhnb08894/controller/AdminInventoryServlet.java` (dòng 117–120).
   - **Thực tế:** `getLowOrOutOfStockItems()` và bộ lọc `stockStatus` bỏ qua `low_stock_threshold` và kiểm tra cứng `< 30`, có thể gây hiển thị cảnh báo "Sắp hết" cho mặt hàng có tồn kho cao hơn ngưỡng cấu hình của dòng đó.

9. **Thiếu cảnh báo thiếu thông số kỹ thuật cho khe `cooler` trong `CompatibilityService.warnMissingSpecs()`**
   - **Vị trí:** `src/java/khanhnb08894/service/CompatibilityService.java` (dòng 104–119).
   - **Thực tế:** Đã có cảnh báo thiếu spec cho `cpu`, `main`, `ram`, `vga`, `psu`, `case`, `monitor`, `ssd`, `hdd`, nhưng chưa có cho `cooler`.

10. **Lọc `caseSize` chỉ tách theo dấu phẩy và chưa chuẩn hóa ký tự phân tách `/` hoặc `;`**
    - **Vị trí:** `src/java/khanhnb08894/service/ProductService.java` (dòng 195).
    - **Thực tế:** `csvContains()` tách chuỗi bằng `.split(",")`, nên các giá trị dạng `"ATX / M-ATX"` hoặc `"ATX; ITX"` có thể bị bỏ sót khi lọc theo `caseSize`.

11. **Đường dẫn cứng `"D:\GitHub\GearZone"` trong `MediaServlet.videoUploadDir()`**
    - **Vị trí:** `src/java/khanhnb08894/controller/MediaServlet.java` (dòng 18).
    - **Thực tế:** Vẫn trỏ cứng về `"D:\GitHub\GearZone\uploads\videos"` thay vì dùng thư mục cấu hình/user home như `uploadDir()`, dễ gây lỗi `404` trên môi trường khác hoặc container.

12. **Chưa escape HTML cho `item.getProductCode()` trong modal của `AdminPurchaseDetailServlet` & chưa xử lý nhánh mặc định khi `type` lạ ở `AdminCatalogServlet`**
    - **Vị trí:** `src/java/khanhnb08894/controller/AdminPurchaseDetailServlet.java` (dòng 236, 261) và `src/java/khanhnb08894/controller/AdminCatalogServlet.java` (dòng 24–37).

---

## 3. Điểm đã hoạt động tốt trên bản `GearZoneJson`

- **Logic `DAMAGED` trong `InventoryService.adjustStock()`:** Khi báo hỏng (`DAMAGED`), hệ thống tăng `damaged_quantity`, giữ nguyên `stock_quantity` (tồn vật lý), giảm tồn khả dụng (`stock - reserved - damaged`) và yêu cầu chọn/nhập đúng số Serial `IN_STOCK` tương ứng.
- **Tính số lượng đạt chuẩn khi chốt `RECEIVED` ở `PurchaseOrdersDAO`:** Đã trừ `missing_quantity`, `wrong_item_quantity`, `damaged_quantity` và đối chiếu khớp số Serial `IN_STOCK` trước khi cộng tồn kho.
- **Engine kiểm tra tương thích `CompatibilityService` & `CompatibilityApiServlet`:** Đã kiểm tra chặt tham số đầu vào (trả `400` khi sai kiểu/âm), trả về `estimatedSystemWattage` và `recommendedPsuWattage`, áp dụng quy tắc động `matrix_json` tránh trùng lặp logic cứng.
- **Chống vượt giới hạn multipart trên form sản phẩm:** `products.jsp` và `product_form.jsp` đã disable các trường thuộc nhóm thông số ẩn (`syncSpecDisabled()`).

---

## 4. Checklist kiểm thử lại sau khi sửa lỗi

- [ ] Đăng nhập bằng tài khoản `STAFF` có quyền `INVENTORY_MANAGE` / `PRODUCT_MANAGE`, truy cập `/admin/product-form`, `/admin/purchases`, `/admin/purchase-detail?poId=...`, `/admin/part-serials?partId=...`, `/admin/supplier-returns` → Truy cập thành công (không bị `403`).
- [ ] Đăng nhập bằng tài khoản `CUSTOMER`, gửi `POST /api/upload` → Bị từ chối quyền truy cập (`403`).
- [ ] Tạo/sửa linh kiện có chọn `seriesId` → Giá trị `series_id` được lưu đúng vào `parts.json`.
- [ ] Truy cập `/admin/supplier-returns` với `dateFrom=2026-12-20&dateTo=2026-12-01` hoặc `dateFrom=abc` → Hiển thị thông báo lỗi thân thiện, không văng trang `500`.
- [ ] Báo hỏng/phục hồi Serial tại `/admin/part-serials` và kiểm tra `/admin/inventory-transactions` → Hiển thị đúng nhãn giao dịch và bộ lọc tương ứng.
