package fourSome.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Don vi cong viec (unit of work) cho cac nghiep vu ghi NHIEU file JSON cung luc
 * (dat don, giu kho, serial, thanh toan, hoan tien...).
 *
 * Cach dung:
 * <pre>
 * try (JsonUnitOfWork uow = JsonUnitOfWork.begin()) {
 *     JsonArray orders = uow.table("orders");      // ban sao lam viec, sua tu do
 *     ... sua orders / inventory / payments ...
 *     uow.commit("Place order GZ...");             // ghi len GitHub, loi thi hoan tac
 * }                                                // khong commit = bo toan bo thay doi
 * </pre>
 *
 * Bao dam (va gioi han - KHONG phai transaction SQL):
 * - Khoa toan cuc trong 1 JVM: cac don vi cong viec chay tuan tu, khong bi ghi de lan nhau
 *   (doc-sua-ghi duoc bao ve). Khoa khong co tac dung giua nhieu instance/tien trinh.
 * - Moi thay doi duoc thuc hien tren ban sao RAM; chi file nao thuc su doi moi bi ghi.
 * - Neu mot file ghi loi giua chung, cac file da ghi truoc do duoc ghi lai ve trang thai
 *   ban dau (best effort). Neu buoc hoan tac cung loi, exception tra ve liet ke ro cac file
 *   co the bi lech de xu ly tay; khong nuot loi.
 * - Cache RAM cua GitHubJsonStore chi duoc cap nhat sau khi GitHub xac nhan tung lan ghi.
 */
public final class JsonUnitOfWork implements AutoCloseable {

    /** Loi khi commit; {@link #getInconsistentTables()} khac rong nghia la hoan tac that bai mot phan. */
    public static final class CommitException extends Exception {
        private final List<String> inconsistentTables;
        public CommitException(String message, Throwable cause, List<String> inconsistentTables) {
            super(message, cause);
            this.inconsistentTables = inconsistentTables;
        }
        public List<String> getInconsistentTables() { return inconsistentTables; }
    }

    private static final ReentrantLock GLOBAL_LOCK = new ReentrantLock(true);

    private final GitHubJsonStore store = new GitHubJsonStore(GitHubConfig.load());
    private final Map<String, JsonArray> original = new LinkedHashMap<>();
    private final Map<String, JsonArray> working = new LinkedHashMap<>();
    private boolean closed;
    private boolean committed;

    private JsonUnitOfWork() {}

    /** Lay khoa va mo don vi cong viec. Phai dong bang try-with-resources. */
    public static JsonUnitOfWork begin() {
        GLOBAL_LOCK.lock();
        return new JsonUnitOfWork();
    }

    /** Ban sao lam viec cua bang (doc tu cache/GitHub lan dau). Sua truc tiep tren mang tra ve. */
    public JsonArray table(String table) throws Exception {
        ensureOpen();
        JsonArray rows = working.get(table);
        if (rows == null) {
            JsonArray loaded = store.readArray(table + ".json");   // da la deep copy
            original.put(table, loaded.deepCopy());
            working.put(table, loaded);
            rows = loaded;
        }
        return rows;
    }

    public JsonObject find(String table, String idColumn, Object id) throws Exception {
        return JsonTableAccess.find(table(table), idColumn, id);
    }

    /** Them dong moi vao bang; tu cap ID neu idColumn chua co gia tri. Tra ve ID. */
    public int insert(String table, String idColumn, JsonObject row) throws Exception {
        JsonArray rows = table(table);
        if (!row.has(idColumn) || row.get(idColumn).isJsonNull()) {
            row.addProperty(idColumn, JsonTableAccess.nextId(rows, idColumn));
        }
        rows.add(row);
        return row.get(idColumn).getAsInt();
    }

    /** Xoa cac dong thoa dieu kien; tra ve so dong bi xoa. */
    public int removeIf(String table, java.util.function.Predicate<JsonObject> predicate) throws Exception {
        JsonArray rows = table(table);
        JsonArray kept = new JsonArray();
        int removed = 0;
        for (JsonElement e : rows) {
            if (e.isJsonObject() && predicate.test(e.getAsJsonObject())) removed++;
            else kept.add(e);
        }
        if (removed > 0) {
            // thay noi dung tai cho de tham chieu rows ben goi van hop le
            while (rows.size() > 0) rows.remove(rows.size() - 1);
            for (JsonElement e : kept) rows.add(e);
        }
        return removed;
    }

    /**
     * Ghi tat ca bang JSON thay doi trong MOT GitHub commit nguyen tu.
     * Neu GraphQL commit that bai thi khong co bang nao duoc ghi mot phan.
     */
    public void commit(String message) throws CommitException {
        ensureOpen();
        Map<String, JsonArray> changed = new LinkedHashMap<>();
        for (Map.Entry<String, JsonArray> entry : working.entrySet()) {
            String table = entry.getKey();
            if (!entry.getValue().equals(original.get(table))) {
                changed.put(table + ".json", entry.getValue());
            }
        }
        try {
            if (!changed.isEmpty()) {
                store.writeArrays(changed, message);
            }
            committed = true;
        } catch (Exception failure) {
            String detail = "Khong the ghi batch JSON (" 
                    + failure.getClass().getSimpleName() + "): " + failure.getMessage();
            throw new CommitException(detail, failure, java.util.Collections.emptyList());
        }
    }

    public boolean isCommitted() { return committed; }

    private void ensureOpen() {
        if (closed) throw new IllegalStateException("JsonUnitOfWork da dong.");
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        working.clear();
        original.clear();
        GLOBAL_LOCK.unlock();
    }
}
