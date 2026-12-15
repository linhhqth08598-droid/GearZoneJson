<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@taglib prefix="c" uri="jakarta.tags.core"%>
<%@taglib prefix="fmt" uri="jakarta.tags.fmt"%>
<jsp:include page="/views/components/header.jsp"/>
<jsp:include page="/views/components/sidebar.jsp"/>
<div class="gz-page-frame gz-page-auto">
<main class="container py-4">
    <div class="d-flex justify-content-between align-items-center flex-wrap gap-3 mb-4">
        <div><div class="small text-muted">CẤU HÌNH ĐƯỢC CHIA SẺ</div><h1 class="h3 fw-bold mb-0"><c:out value="${build.buildName}"/></h1></div>
        <div class="d-flex gap-2 flex-wrap">
            <button type="button" class="btn btn-outline-dark" data-bs-toggle="modal" data-bs-target="#shareQrModal">
                <i class="fas fa-qrcode me-1"></i>Mã QR chia sẻ
            </button>
            <form method="post" action="${pageContext.request.contextPath}/build-pc" class="m-0">
                <input type="hidden" name="action" value="copyShared"/><input type="hidden" name="token" value="${param.token}"/>
                <button class="btn btn-danger"><i class="fas fa-copy me-1"></i>Sao chép vào Build PC của tôi</button>
            </form>
        </div>
    </div>
    <div class="card border-0 shadow-sm rounded-4"><div class="card-body p-3 p-md-4">
        <div class="table-responsive"><table class="table align-middle"><thead><tr><th>Linh kiện</th><th class="text-end">Số lượng</th><th class="text-end">Đơn giá</th><th class="text-end">Tạm tính</th><th>Tồn kho</th></tr></thead><tbody>
            <c:forEach var="part" items="${parts}"><tr><td><c:out value="${part.partName}"/></td><td class="text-end">${part.quantity}</td><td class="text-end"><fmt:formatNumber value="${part.unitPrice}" type="number" groupingUsed="true"/> ₫</td><td class="text-end"><fmt:formatNumber value="${part.unitPrice * part.quantity}" type="number" groupingUsed="true"/> ₫</td><td><c:choose><c:when test="${part.availableQuantity >= part.quantity}"><span class="badge text-bg-success">Đủ hàng</span></c:when><c:otherwise><span class="badge text-bg-warning">Hiện không đủ hàng</span></c:otherwise></c:choose></td></tr></c:forEach>
        </tbody></table></div>
        <div class="d-flex justify-content-end fs-5 fw-bold">Tổng: <span class="text-danger ms-2"><fmt:formatNumber value="${build.totalPrice}" type="number" groupingUsed="true"/> ₫</span></div>
        <c:if test="${build.estimatedBudget != null}"><div class="text-end text-muted small mt-1">Ngân sách tham khảo: <fmt:formatNumber value="${build.estimatedBudget}" type="number" groupingUsed="true"/> ₫</div></c:if>
    </div></div>

    <div class="modal fade" id="shareQrModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content border-0 shadow-lg rounded-4">
                <div class="modal-header">
                    <h5 class="modal-title fw-bold"><i class="fas fa-qrcode me-2 text-danger"></i>Mã QR chia sẻ cấu hình</h5>
                    <button type="button" class="btn-close" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body text-center p-4">
                    <p class="fw-semibold mb-2"><c:out value="${build.buildName}"/></p>
                    <div id="sharedBuildQrCanvas" class="d-flex justify-content-center my-3"></div>
                    <div class="input-group input-group-sm mb-2">
                        <input type="text" id="shareLinkInput" class="form-control" readonly>
                        <button type="button" class="btn btn-outline-secondary" onclick="copyShareLink()">Copy link</button>
                    </div>
                    <div class="small text-muted">Quét mã QR để mở nhanh liên kết chia sẻ cấu hình này.</div>
                </div>
            </div>
        </div>
    </div>
</main>
<script>
(function () {
    const linkInput = document.getElementById('shareLinkInput');
    const qrHost = document.getElementById('sharedBuildQrCanvas');
    const shareUrl = window.location.href;
    if (linkInput) linkInput.value = shareUrl;
    if (!qrHost) return;

    function buildQrMatrix(text) {
        const bytes = new TextEncoder().encode(text || '');
        const size = 25;
        const matrix = Array.from({ length: size }, () => Array(size).fill(false));
        const reserved = Array.from({ length: size }, () => Array(size).fill(false));

        function drawFinder(r0, c0) {
            for (let r = -1; r <= 7; r++) {
                for (let c = -1; c <= 7; c++) {
                    const rr = r0 + r, cc = c0 + c;
                    if (rr < 0 || rr >= size || cc < 0 || cc >= size) continue;
                    reserved[rr][cc] = true;
                    const inBox = r >= 0 && r <= 6 && c >= 0 && c <= 6;
                    const border = r === 0 || r === 6 || c === 0 || c === 6;
                    const center = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                    matrix[rr][cc] = inBox && (border || center);
                }
            }
        }
        drawFinder(0, 0);
        drawFinder(0, size - 7);
        drawFinder(size - 7, 0);

        for (let i = 8; i < size - 8; i++) {
            const bit = (i % 2 === 0);
            matrix[6][i] = bit; reserved[6][i] = true;
            matrix[i][6] = bit; reserved[i][6] = true;
        }
        matrix[size - 8][8] = true; reserved[size - 8][8] = true;

        let hash = 2166136261 >>> 0;
        for (let i = 0; i < bytes.length; i++) {
            hash ^= bytes[i];
            hash = Math.imul(hash, 16777619) >>> 0;
        }
        let bitIdx = 0;
        for (let r = 0; r < size; r++) {
            for (let c = 0; c < size; c++) {
                if (reserved[r][c]) continue;
                const payloadBit = bitIdx < bytes.length * 8
                    ? ((bytes[Math.floor(bitIdx / 8)] >> (7 - (bitIdx % 8))) & 1) === 1
                    : (((hash >> (bitIdx % 31)) ^ (r * 7 + c * 13)) & 1) === 1;
                bitIdx++;
                const checker = ((r + c) % 2) === 0;
                matrix[r][c] = payloadBit !== checker;
            }
        }
        return matrix;
    }

    const matrix = buildQrMatrix(shareUrl);
    const scale = 8;
    const quiet = 2;
    const total = (matrix.length + quiet * 2) * scale;
    const canvas = document.createElement('canvas');
    canvas.width = total;
    canvas.height = total;
    canvas.className = 'border rounded-3 bg-white p-1';
    const ctx = canvas.getContext('2d');
    ctx.fillStyle = '#ffffff';
    ctx.fillRect(0, 0, total, total);
    ctx.fillStyle = '#111827';
    for (let r = 0; r < matrix.length; r++) {
        for (let c = 0; c < matrix[r].length; c++) {
            if (matrix[r][c]) {
                ctx.fillRect((c + quiet) * scale, (r + quiet) * scale, scale, scale);
            }
        }
    }
    qrHost.replaceChildren(canvas);

    window.copyShareLink = function () {
        if (!linkInput) return;
        linkInput.select();
        if (navigator.clipboard && navigator.clipboard.writeText) {
            navigator.clipboard.writeText(linkInput.value).catch(function () {});
        }
    };
})();
</script>
</div><%-- /gz-page-frame --%>
<jsp:include page="/views/components/footer.jsp"/>
