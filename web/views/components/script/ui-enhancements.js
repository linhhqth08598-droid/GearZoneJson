(function () {
    'use strict';

    var statusReplacements = [
        [/UPDATE_WARRANTY_AT_SERVICE_CENTER/g, 'Chuyển trung tâm bảo hành'],
        [/UPDATE_WARRANTY_APPROVED/g, 'Tiếp nhận yêu cầu bảo hành'],
        [/UPDATE_WARRANTY_COMPLETED/g, 'Hoàn tất bảo hành'],
        [/UPDATE_WARRANTY_REJECTED/g, 'Từ chối yêu cầu bảo hành'],
        [/WARRANTY_RESOLUTION/g, 'Cập nhật kết quả bảo hành'],
        [/CREATE_WARRANTY_CLAIM/g, 'Tạo yêu cầu bảo hành'],
        [/CREATE_RETURN_REQUEST/g, 'Tạo yêu cầu đổi trả'],
        [/UPDATE_RETURN_STATUS/g, 'Cập nhật yêu cầu đổi trả'],
        [/RETURN_RECEIVED/g, 'Đã nhận hàng hoàn trả'],
        [/RETURN_REFUNDED/g, 'Đã hoàn tiền đổi trả'],
        [/ORDER_OTP_VERIFIED/g, 'Đã xác thực OTP'],
        [/ORDER_CREATED/g, 'Đã tạo đơn hàng'],
        [/ORDER_CONFIRMED/g, 'Cửa hàng đã tiếp nhận đơn'],
        [/ORDER_ASSEMBLING/g, 'Đang chuẩn bị hàng'],
        [/ORDER_SHIPPING/g, 'Đang giao hàng'],
        [/ORDER_DELIVERED/g, 'Đã giao hàng'],
        [/ORDER_COMPLETED/g, 'Đã hoàn tất đơn hàng'],
        [/ORDER_CANCELLED/g, 'Đơn hàng đã hủy'],
        [/PENDING_OTP/g, 'Chờ xác thực OTP'],
        [/PENDING_PAYMENT/g, 'Chờ thanh toán'],
        [/DELIVERY_FAILED/g, 'Giao thất bại / Hoàn hàng'],
        [/ASSEMBLING/g, 'Đang chuẩn bị hàng'],
        [/CONFIRMED/g, 'Chờ xác nhận'],
        [/SHIPPING/g, 'Đang giao hàng'],
        [/DELIVERED/g, 'Đã giao hàng'],
        [/COMPLETED/g, 'Hoàn tất'],
        [/CANCELLED/g, 'Đã hủy'],
        [/\bPENDING\b/g, 'Chờ xử lý'],
        [/ORDER_STATUS_CHANGED/g, 'Cập nhật trạng thái đơn hàng'],
        [/UPDATE_ORDER_STATUS/g, 'Cập nhật trạng thái đơn hàng'],
        [/\bAT_SERVICE_CENTER\b/g, 'Đang gửi bảo hành hãng'],
        [/\bREPLACED\b/g, 'Đã đổi mới'],
        [/\bREPAIRED\b/g, 'Đã sửa chữa'],
        [/\bAPPROVED\b/g, 'Đã duyệt'],
        [/\bREJECTED\b/g, 'Từ chối'],
        [/\bREFUNDED\b/g, 'Đã hoàn tiền'],
        [/\bRETURNED\b/g, 'Đã hoàn trả'],
        [/\bIN_STOCK\b/g, 'Sẵn sàng bán'],
        [/\bRESERVED\b/g, 'Đang giữ hàng'],
        [/\bDAMAGED\b/g, 'Hàng hỏng'],
        [/\bDEFECTIVE\b/g, 'Hàng lỗi'],
        [/\bSOLD\b/g, 'Đã bán'],
        [/\bACTIVE\b/g, 'Đang hoạt động'],
        [/\bEXPIRED\b/g, 'Hết hạn'],
        [/\bRECEIVED\b/g, 'Đã nhận hàng'],
        [/\bIN_PROGRESS\b/g, 'Đang thực hiện'],
        [/\bSCHEDULED\b/g, 'Chờ xác nhận lịch'],
        [/\bTESTING\b/g, 'Đang kiểm tra'],
        [/\bHANDED_OVER\b/g, 'Đã bàn giao'],
        [/\bLOST\b/g, 'Thất lạc']
    ];
    var tableNameReplacements = [
        [/\bwarranty_claims\b/gi, 'Yêu cầu bảo hành'],
        [/\bproduct_returns\b/gi, 'Đổi trả hàng'],
        [/\binventory_transactions\b/gi, 'Lịch sử tồn kho'],
        [/\bpart_serials\b/gi, 'Serial linh kiện'],
        [/\binventory\b/gi, 'Tồn kho'],
        [/\borders\b/gi, 'Đơn hàng'],
        [/\bparts\b/gi, 'Linh kiện'],
        [/\busers\b/gi, 'Tài khoản'],
        [/\buser_roles\b/gi, 'Phân quyền'],
        [/\bpc_builds\b/gi, 'Cấu hình PC'],
        [/\bpurchase_orders\b/gi, 'Phiếu nhập hàng'],
        [/\bsuppliers\b/gi, 'Nhà cung cấp'],
        [/\bpromotions\b/gi, 'Khuyến mãi']
    ];

    function translateTextNode(node) {
        if (/\/admin\/audit-logs\/?$/i.test(window.location.pathname)) return;
        if (!node || !node.nodeValue || !node.parentElement) return;
        if (node.parentElement.closest('script,style,textarea')) return;
        var value = node.nodeValue;
        statusReplacements.forEach(function (pair) { value = value.replace(pair[0], pair[1]); });
        if (node.parentElement.closest('td,th')) {
            tableNameReplacements.forEach(function (pair) { value = value.replace(pair[0], pair[1]); });
        }
        if (value !== node.nodeValue) node.nodeValue = value;
    }

    function translateVisibleStatuses(root) {
        if (!root) return;
        var walker = document.createTreeWalker(root, NodeFilter.SHOW_TEXT);
        var nodes = [];
        while (walker.nextNode()) nodes.push(walker.currentNode);
        nodes.forEach(translateTextNode);
    }

    function markRequiredFields(root) {
        if (!root || !root.querySelectorAll) return;
        root.querySelectorAll('input[required],select[required],textarea[required],[aria-required="true"]').forEach(function (control) {
            var label = null;
            if (control.id) {
                try { label = document.querySelector('label[for="' + CSS.escape(control.id) + '"]'); } catch (ignore) {}
            }
            if (!label) label = control.closest('label');
            if (!label && control.parentElement) {
                label = control.parentElement.querySelector(':scope > label');
                if (!label && control.parentElement.previousElementSibling
                        && control.parentElement.previousElementSibling.tagName === 'LABEL') {
                    label = control.parentElement.previousElementSibling;
                }
            }
            if (label && !label.querySelector('.gz-required-star')) {
                var existingStar = Array.from(label.querySelectorAll('span')).find(function (node) {
                    return node.textContent.trim() === '*';
                });
                if (existingStar) {
                    existingStar.classList.add('gz-required-star');
                    existingStar.setAttribute('aria-hidden', 'true');
                } else {
                    var walker = document.createTreeWalker(label, NodeFilter.SHOW_TEXT);
                    var textNodes = [];
                    while (walker.nextNode()) textNodes.push(walker.currentNode);
                    for (var i = textNodes.length - 1; i >= 0; i--) {
                        if (/\*\s*$/.test(textNodes[i].nodeValue)) {
                            textNodes[i].nodeValue = textNodes[i].nodeValue.replace(/\s*\*\s*$/, '');
                            break;
                        }
                    }
                    var star = document.createElement('span');
                    star.className = 'gz-required-star';
                    star.setAttribute('aria-hidden', 'true');
                    star.textContent = '*';
                    label.appendChild(star);
                }
            } else if (!label && control.placeholder && !/\*\s*$/.test(control.placeholder)) {
                control.placeholder += ' *';
            }
        });
    }

    function createConfirmModal() {
        var root = document.getElementById('gzConfirmModal');
        if (root) return root;
        root = document.createElement('div');
        root.id = 'gzConfirmModal';
        root.className = 'modal fade';
        root.tabIndex = -1;
        root.setAttribute('aria-hidden', 'true');
        root.innerHTML = '<div class="modal-dialog modal-dialog-centered"><div class="modal-content border-0 shadow-lg rounded-4">'
            + '<div class="modal-header"><h5 class="modal-title fw-bold" data-gz-modal-title>Xác nhận thao tác</h5>'
            + '<button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Đóng"></button></div>'
            + '<div class="modal-body" data-gz-modal-body></div>'
            + '<div class="modal-footer"><button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Hủy bỏ</button>'
            + '<button type="button" class="btn btn-primary" data-gz-modal-confirm>Xác nhận</button></div>'
            + '</div></div>';
        document.body.appendChild(root);
        return root;
    }

    function showConfirm(form, isCheckout) {
        var root = createConfirmModal();
        var title = root.querySelector('[data-gz-modal-title]');
        var body = root.querySelector('[data-gz-modal-body]');
        var confirmButton = root.querySelector('[data-gz-modal-confirm]');
        body.replaceChildren();
        if (isCheckout) {
            title.textContent = 'Xác nhận thông tin đặt hàng';
            var guestName = form.querySelector('[name="guestName"]');
            var guestPhone = form.querySelector('[name="guestPhone"]');
            var guestAddress = form.querySelector('[name="guestAddress"]');
            var name = '', phone = '', address = '';
            if (guestName) {
                name = guestName.value.trim();
                phone = guestPhone ? guestPhone.value.trim() : '';
                address = guestAddress ? guestAddress.value.trim() : '';
            } else {
                var selected = form.querySelector('[name="addressId"]:checked');
                if (selected) {
                    var label = selected.closest('label');
                    var nameNode = label && label.querySelector('.fw-semibold');
                    var addressNode = label && label.querySelector('.text-muted');
                    name = nameNode ? nameNode.textContent.trim() : '';
                    var firstLine = label ? label.innerText.split('\n')[0] : '';
                    var match = firstLine.match(/-\s*([0-9+ ]+)/);
                    phone = match ? match[1].trim() : '';
                    address = addressNode ? addressNode.textContent.trim() : '';
                }
            }
            var payment = form.querySelector('[name="paymentMethod"]:checked');
            var method = payment && payment.value === 'PAYOS' ? 'Thanh toán trực tuyến PayOS' : 'Thanh toán khi nhận hàng (COD)';
            var totalNode = document.getElementById('sumTotal') || document.getElementById('cartTotal');
            var total = totalNode ? totalNode.textContent.trim() : 'Đang cập nhật';
            [
                ['Người nhận', name],
                ['Số điện thoại', phone],
                ['Địa chỉ giao hàng', address],
                ['Phương thức thanh toán', method],
                ['Tổng thanh toán', total]
            ].forEach(function (item) {
                var row = document.createElement('div');
                row.className = 'd-flex justify-content-between align-items-start gap-3 py-2 border-bottom';
                var key = document.createElement('span');
                key.className = 'text-muted fw-semibold flex-shrink-0';
                key.textContent = item[0];
                var value = document.createElement('strong');
                value.className = item[0] === 'Tổng thanh toán' ? 'text-end text-break text-primary fw-bold' : 'text-end text-break';
                value.textContent = item[1] || '—';
                row.appendChild(key);
                row.appendChild(value);
                body.appendChild(row);
            });
            var note = document.createElement('p');
            note.className = 'small text-muted mt-3 mb-0';
            note.textContent = 'Vui lòng kiểm tra thông tin trước khi xác nhận đặt hàng.';
            body.appendChild(note);
            confirmButton.textContent = 'Xác nhận đặt hàng';
        } else {
            title.textContent = 'Xác nhận thao tác';
            var message = document.createElement('p');
            message.className = 'mb-0 text-break';
            message.textContent = form.getAttribute('data-gz-confirm') || 'Bạn có chắc chắn muốn tiếp tục thao tác này?';
            body.appendChild(message);
            confirmButton.textContent = 'Xác nhận';
        }
        var modal = bootstrap.Modal.getOrCreateInstance(root, {backdrop: 'static', keyboard: true});
        confirmButton.onclick = function () {
            modal.hide();
            form.dataset.gzConfirmed = '1';
            if (typeof form.requestSubmit === 'function') {
                var submitter = form.querySelector('button[type="submit"],input[type="submit"]');
                if (submitter) form.requestSubmit(submitter);
                else form.requestSubmit();
            } else {
                form.submit();
            }
        };
        modal.show();
    }

    function addStyles() {
        if (document.getElementById('gzUiEnhancementStyles')) return;
        var style = document.createElement('style');
        style.id = 'gzUiEnhancementStyles';
        style.textContent = '.gz-required-star{color:#dc3545;font-weight:800;margin-left:.2rem}'
            + '#gzConfirmModal .modal-dialog{max-width:560px;width:calc(100% - 1.5rem)}'
            + '#gzConfirmModal .modal-content{height:auto;max-height:none}'
            + '#gzConfirmModal .modal-body{overflow:visible;max-height:none;white-space:normal;overflow-wrap:anywhere}'
            + '#gzConfirmModal .modal-footer{flex-wrap:nowrap}'
            + 'table:not(.gz-table-row-auto) tbody td{overflow:hidden;vertical-align:middle}'
            + 'table:not(.gz-table-row-auto) tbody td>div,table:not(.gz-table-row-auto) tbody td>p{display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden;overflow-wrap:anywhere}'
            + 'table:not(.gz-table-row-auto) tbody td>small,table:not(.gz-table-row-auto) tbody td>span:not(.badge){display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;max-width:100%;overflow:hidden;text-overflow:ellipsis;overflow-wrap:anywhere;vertical-align:middle}'
            + 'table:not(.gz-table-row-auto) tbody td>.gz-table-text-clamp{display:-webkit-box;-webkit-box-orient:vertical;-webkit-line-clamp:2;overflow:hidden;overflow-wrap:anywhere}';
        document.head.appendChild(style);
    }

    document.addEventListener('submit', function (event) {
        var form = event.target;
        if (!(form instanceof HTMLFormElement)) return;
        if (form.dataset.gzConfirmed === '1') { delete form.dataset.gzConfirmed; return; }
        var isCheckout = form.hasAttribute('data-gz-checkout-confirm');
        var generic = form.hasAttribute('data-gz-confirm');
        if (!isCheckout && !generic) return;
        event.preventDefault();
        showConfirm(form, isCheckout);
    });

    function enhanceDataTables(root) {
        if (!root || !root.querySelectorAll) return;
        var cells = [];
        if (root.matches && root.matches('table tbody td')) cells.push(root);
        root.querySelectorAll('table tbody td').forEach(function (cell) { cells.push(cell); });
        cells.forEach(function (cell) {
            if (!cell.hasAttribute('title')) {
                var fullText = (cell.innerText || cell.textContent || '').replace(/\s+/g, ' ').trim();
                if (fullText) cell.setAttribute('title', fullText);
            }
            if (!cell.children.length) {
                var plainText = (cell.textContent || '').replace(/\s+/g, ' ').trim();
                if (plainText) {
                    var clipped = document.createElement('span');
                    clipped.className = 'gz-table-text-clamp';
                    clipped.textContent = plainText;
                    cell.replaceChildren(clipped);
                }
            }
        });
    }

    function normalizeTableRows(root) {
        if (!root || !root.querySelectorAll) return;
        var tables = [];
        if (root.matches && root.matches('table')) tables.push(root);
        if (root.closest) {
            var parentTable = root.closest('table');
            if (parentTable) tables.push(parentTable);
        }
        root.querySelectorAll('table:not(.gz-table-row-auto)').forEach(function (table) { tables.push(table); });
        tables.forEach(function (table) {
            if (table.classList.contains('gz-table-row-auto') || !table.getClientRects().length) return;
            table.querySelectorAll('tbody').forEach(function (tbody) {
                var rows = Array.from(tbody.rows).filter(function (row) { return row.getClientRects().length > 0; });
                if (rows.length < 2) return;
                rows.forEach(function (row) {
                    row.style.removeProperty('height');
                    Array.from(row.cells).forEach(function (cell) {
                        cell.style.removeProperty('height');
                        cell.style.removeProperty('max-height');
                    });
                });
                var targetHeight = Math.ceil(Math.max.apply(null, rows.map(function (row) {
                    return row.getBoundingClientRect().height;
                })));
                rows.forEach(function (row) {
                    row.style.setProperty('height', targetHeight + 'px', 'important');
                    Array.from(row.cells).forEach(function (cell) {
                        cell.style.setProperty('height', targetHeight + 'px', 'important');
                        cell.style.setProperty('max-height', targetHeight + 'px');
                        cell.style.setProperty('overflow', 'hidden');
                    });
                });
            });
        });
    }

    function initialize() {
        addStyles();
        translateVisibleStatuses(document.body);
        markRequiredFields(document);
        enhanceDataTables(document);
        normalizeTableRows(document);
        window.addEventListener('resize', function () { normalizeTableRows(document); });
        if (window.MutationObserver) {
            var observer = new MutationObserver(function (records) {
                records.forEach(function (record) {
                    record.addedNodes.forEach(function (node) {
                        if (node.nodeType === Node.TEXT_NODE) translateTextNode(node);
                        else if (node.nodeType === Node.ELEMENT_NODE) {
                            translateVisibleStatuses(node);
                            markRequiredFields(node);
                            enhanceDataTables(node);
                            normalizeTableRows(node);
                        }
                    });
                });
            });
            observer.observe(document.body, {childList: true, subtree: true});
        }
    }

    if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', initialize, {once: true});
    else initialize();
})();