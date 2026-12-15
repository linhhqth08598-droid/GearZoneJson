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
        [/\bINACTIVE\b/g, 'Đã ẩn'],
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
            if (control.hasAttribute('data-no-required-mark') || control.closest('[data-no-required-mark="true"]')) return;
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
                ['Phương thức thanh toán', method]
            ].forEach(function (item) {
                var row = document.createElement('div');
                row.className = 'd-flex justify-content-between align-items-start gap-3 py-2 border-bottom';
                var key = document.createElement('span');
                key.className = 'text-muted fw-semibold';
                key.style.minWidth = '135px';
                key.style.flexShrink = '0';
                key.textContent = item[0];
                var value = document.createElement('strong');
                value.className = 'text-break';
                value.style.textAlign = 'right';
                value.style.flex = '1';
                value.style.minWidth = '0';
                value.textContent = item[1] || '—';
                row.appendChild(key);
                row.appendChild(value);
                body.appendChild(row);
            });
            var products = document.querySelectorAll('#checkoutOrderForm .gz-order-item');
            if (products.length) {
                var productBox = document.createElement('div');
                productBox.className = 'gz-confirm-products mt-3 mb-2';
                productBox.style.background = '#f8fafc';
                productBox.style.borderRadius = '8px';
                productBox.style.padding = '10px 12px';
                var productTitle = document.createElement('div');
                productTitle.className = 'small fw-bold mb-1';
                productTitle.textContent = 'Sản phẩm đang đặt';
                productBox.appendChild(productTitle);
                Array.prototype.forEach.call(products, function (product) {
                    var productName = product.querySelector('.gz-order-item-name');
                    var productMeta = product.querySelector('.gz-order-item-meta');
                    var quantityMatch = productMeta ? productMeta.textContent.match(/Số lượng:[ ]*([0-9]+)/i) : null;
                    var line = document.createElement('div');
                    line.className = 'small text-break';
                    line.textContent = (productName ? productName.textContent.trim() : 'Linh kiện') + ' × ' + (quantityMatch ? quantityMatch[1] : '1');
                    productBox.appendChild(line);
                });
                body.appendChild(productBox);
            }
            var totalRow = document.createElement('div');
            totalRow.className = 'd-flex justify-content-between align-items-center gap-3 py-2 border-top mt-2';
            var totalKey = document.createElement('span');
            totalKey.className = 'fw-bold';
            totalKey.style.minWidth = '135px';
            totalKey.style.flexShrink = '0';
            totalKey.textContent = 'Tổng thanh toán';
            var totalValue = document.createElement('strong');
            totalValue.className = 'text-primary fw-bold gz-confirm-total-value';
            totalValue.style.textAlign = 'right';
            totalValue.style.flex = '1';
            totalValue.style.textDecoration = 'none';
            totalValue.textContent = total;
            totalRow.appendChild(totalKey);
            totalRow.appendChild(totalValue);
            body.appendChild(totalRow);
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
        var modal = bootstrap.Modal.getOrCreateInstance(root, {backdrop: true, keyboard: true});
        if (!root.dataset.gzConfirmLifecycleBound) {
            root.dataset.gzConfirmLifecycleBound = '1';
            root.addEventListener('show.bs.modal', function () { document.body.classList.add('gz-modal-open'); });
            root.addEventListener('hidden.bs.modal', function () { document.body.classList.remove('gz-modal-open'); });
            var modalOverlay = root;
            var blockBackgroundGesture = function (event) {
                if (!event.target.closest || !event.target.closest('.modal-dialog')) {
                    event.preventDefault();
                }
            };
            modalOverlay.addEventListener('wheel', blockBackgroundGesture, { passive: false });
            modalOverlay.addEventListener('touchmove', blockBackgroundGesture, { passive: false });
            root.addEventListener('click', function (e) {
                if (e.target === root) modal.hide();
            });
        }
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

    function applyFixedColumnGrid(root) {
        if (!root || !root.querySelectorAll) return;
        var tables = [];
        if (root.tagName === 'TABLE') tables.push(root);
        else tables = Array.prototype.slice.call(root.querySelectorAll('table'));
        tables.forEach(function (table) {
            table.style.tableLayout = 'fixed';
            table.style.width = '100%';
            var headerRow = table.querySelector('thead tr') || table.querySelector('tr');
            if (!headerRow) return;
            var cells = Array.prototype.slice.call(headerRow.cells || []);
            if (!cells.length) return;
            var actionIndex = -1;
            var skuIndex = -1;
            cells.forEach(function (cell, index) {
                var label = (cell.textContent || '').trim().toLowerCase();
                if (label.normalize) label = label.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
                label = label.replace(/\u0111/g, 'd').replace(/[^a-z0-9# ]/g, ' ').replace(/\s+/g, ' ');
                if (/(thao tac|action|chuc nang)/.test(label)) actionIndex = index;
                if (/(ma sp|ma linh kien|sku|product code)/.test(label)) skuIndex = index;
            });
            var existing = table.querySelector(':scope > colgroup');
            if (existing) {
                var cols = Array.prototype.slice.call(existing.children);
                if (actionIndex >= 0 && cols[actionIndex]) {
                    var actionWidth = table.classList.contains('admin-products-table') ? 215 : 190;
                    cols[actionIndex].style.width = actionWidth + 'px';
                    cols[actionIndex].style.minWidth = (actionWidth - 10) + 'px';
                    cells[actionIndex].style.width = actionWidth + 'px';
                    cells[actionIndex].style.minWidth = (actionWidth - 10) + 'px';
                    table.setAttribute('data-gz-action-column', 'true');
                }
                if (skuIndex >= 0 && cols[skuIndex]) cols[skuIndex].style.minWidth = '190px';
                return;
            }
            if (table.classList.contains('spec-table')) return;
            var weights = [];
            cells.forEach(function (cell) {
                var label = (cell.textContent || '').trim().toLowerCase();
                if (label.normalize) label = label.normalize('NFD').replace(/[\u0300-\u036f]/g, '');
                label = label.replace(/\u0111/g, 'd').replace(/[^a-z0-9# ]/g, ' ').replace(/\s+/g, ' ');
                var weight = 1;
                if (/^(#|stt|id)$/.test(label)) weight = 0.62;
                else if (/(ma |code|serial)/.test(label)) weight = 0.82;
                else if (/(ten|san pham|linh kien|mo ta|dia chi|noi dung|khach hang|nha cung cap)/.test(label)) weight = 1.75;
                else if (/(ngay|thoi gian|date|time|han)/.test(label)) weight = 1.18;
                else if (/(gia|tien|tong|thanh toan|amount|price|so luong)/.test(label)) weight = 1.12;
                else if (/(trang thai|status)/.test(label)) weight = 0.98;
                else if (/(thao tac|action|chuc nang)/.test(label)) weight = 2.0;
                var span = Math.max(1, cell.colSpan || 1);
                for (var i = 0; i < span; i++) weights.push(weight / span);
            });
            var total = weights.reduce(function (sum, value) { return sum + value; }, 0);
            if (!total || weights.length < 2) return;
            var colgroup = document.createElement('colgroup');
            weights.forEach(function (weight, index) {
                var col = document.createElement('col');
                col.style.width = (weight / total * 100).toFixed(4) + '%';
                if (index === actionIndex) {
                    var actionWidth = table.classList.contains('admin-products-table') ? 215 : 190;
                    col.style.width = actionWidth + 'px';
                    col.style.minWidth = (actionWidth - 10) + 'px';
                    cells[index].style.width = actionWidth + 'px';
                    cells[index].style.minWidth = (actionWidth - 10) + 'px';
                    table.setAttribute('data-gz-action-column', 'true');
                }
                if (index === skuIndex) col.style.minWidth = '190px';
                colgroup.appendChild(col);
            });
            table.insertBefore(colgroup, table.firstChild);
            table.setAttribute('data-gz-fixed-columns', 'true');
        });
    }

    function initialize() {
        if (!document.querySelector('.admin-wrapper, .admin-content')) document.body.classList.add('gz-user-page');
        addStyles();
        translateVisibleStatuses(document.body);
        markRequiredFields(document);
        applyFixedColumnGrid(document);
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
                            applyFixedColumnGrid(node);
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


    // Mark the customer layout synchronously before installing shared controls.
    if (!document.querySelector('.admin-wrapper, .admin-content')) document.body.classList.add('gz-user-page');

    /* Compact product and serial lists on customer order history. */
    (function installOrderHistoryExpanders() {
        function addToggle(container, hiddenItems, label) {
            if (!hiddenItems.length || container.querySelector(':scope > .gz-order-expand-toggle')) return;
            var expanded = false;
            var button = document.createElement('button');
            button.type = 'button';
            button.className = 'gz-order-expand-toggle';
            button.setAttribute('aria-expanded', 'false');
            function update() {
                hiddenItems.forEach(function (item) { item.hidden = !expanded; });
                button.textContent = expanded ? '\u25b2 Thu g\u1ecdn' : '\u25bc Xem th\u00eam ' + hiddenItems.length + ' ' + label;
                button.setAttribute('aria-expanded', String(expanded));
            }
            button.addEventListener('click', function () { expanded = !expanded; update(); });
            container.appendChild(button);
            update();
        }

        function initializeOrderHistory(root) {
            if (!document.body.classList.contains('gz-user-page')) return;
            var scope = root && root.querySelectorAll ? root : document;
            var lists = [];
            if (scope.matches && scope.matches('.gz-order-history-items')) lists.push(scope);
            scope.querySelectorAll('.gz-order-history-items').forEach(function (node) { lists.push(node); });
            lists.forEach(function (list) {
                if (list.dataset.gzCompactReady === '1') return;
                list.dataset.gzCompactReady = '1';
                var products = Array.prototype.slice.call(list.querySelectorAll(':scope > .gz-order-history-item'));
                if (products.length > 1) addToggle(list, products.slice(1), 's\u1ea3n ph\u1ea9m kh\u00e1c');
            });

            var serialLists = [];
            if (scope.matches && scope.matches('.gz-order-serial-list')) serialLists.push(scope);
            scope.querySelectorAll('.gz-order-serial-list').forEach(function (node) { serialLists.push(node); });
            serialLists.forEach(function (list) {
                if (list.dataset.gzCompactReady === '1') return;
                list.dataset.gzCompactReady = '1';
                var serials = Array.prototype.slice.call(list.querySelectorAll('.gz-order-serial-entry'));
                if (serials.length > 3) addToggle(list, serials.slice(3), 'm\u00e3 Serial');
            });
        }
        if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', function () { initializeOrderHistory(document); }, { once: true });
        else initializeOrderHistory(document);
        if (window.MutationObserver) {
            var observer = new MutationObserver(function (records) {
                records.forEach(function (record) { record.addedNodes.forEach(function (node) {
                    if (node.nodeType === Node.ELEMENT_NODE) initializeOrderHistory(node);
                }); });
            });
            observer.observe(document.documentElement, { childList: true, subtree: true });
        }
    })();

    /* Global table AJAX pagination: update only the selected table and its pager.
       The address bar is intentionally immutable; pagination state stays in the DOM. */
    (function installAjaxPagination() {
        var pendingByPager = new WeakMap();

        function paginationRoot(control) {
            var nav = control.closest('nav');
            if (nav && (nav.querySelector('.pagination')
                    || /pagination|phan\s*trang/i.test(nav.getAttribute('aria-label') || ''))) return nav;
            return control.closest('.pagination, [data-pagination], .pagination-container');
        }

        function allPaginationRoots(doc) {
            var roots = [];
            Array.prototype.forEach.call(doc.querySelectorAll('nav, .pagination, [data-pagination], .pagination-container'), function (node) {
                var isPagerNav = node.matches('nav') && (node.querySelector('.pagination')
                    || /pagination|phan\s*trang/i.test(node.getAttribute('aria-label') || ''));
                var isPagerContainer = node.matches('.pagination, [data-pagination], .pagination-container');
                if (!isPagerNav && !isPagerContainer) return;
                if (node.matches('.pagination') && node.closest('nav')) return;
                if (roots.indexOf(node) < 0) roots.push(node);
            });
            return roots;
        }

        function previousTable(doc, pager) {
            var tables = Array.prototype.slice.call(doc.querySelectorAll('table'));
            var preceding = tables.filter(function (table) {
                return !!(pager.compareDocumentPosition(table) & Node.DOCUMENT_POSITION_PRECEDING);
            });
            return preceding.length ? preceding[preceding.length - 1] : null;
        }

        function collectionCandidates(doc) {
            return Array.prototype.slice.call(doc.querySelectorAll(
                '.row, .list-group, [data-pagination-content], .product-grid, .order-history-list'
            )).filter(function (node) {
                return node.querySelectorAll('.card, .pcard, .product-card, .product-item, .gz-order-history-items').length >= 2
                    || (node.matches('.list-group') && node.children.length >= 2);
            });
        }

        function previousCollection(doc, pager) {
            var node = pager.previousElementSibling;
            for (var i = 0; node && i < 5; i++, node = node.previousElementSibling) {
                if (node.matches('.row, .list-group, [data-pagination-content], .product-grid, .order-history-list')
                        || node.querySelectorAll('.card, .product-card, .product-item').length >= 2) return node;
            }
            return null;
        }

        function normalizeTargetUrl(url) {
            var context = (window.location.pathname.split('/')[1] || '').trim();
            if (context) {
                var duplicatePrefix = '/' + context + '/' + context + '/';
                if (url.pathname.indexOf(duplicatePrefix) === 0) {
                    url.pathname = url.pathname.replace(duplicatePrefix, '/' + context + '/');
                }
            }
            return url;
        }

        function pageUrl(control, pager) {
            var raw = control.getAttribute('href') || control.getAttribute('data-url')
                || control.getAttribute('data-page-url') || control.getAttribute('formaction');
            if (raw && raw !== '#') return normalizeTargetUrl(new URL(raw, window.location.href));

            var page = control.getAttribute('data-page') || control.getAttribute('data-page-number');
            var onclick = control.getAttribute('onclick') || '';
            if (!page && onclick) {
                var call = onclick.match(/\(([^)]*)\)/);
                if (call) {
                    var numericArgs = call[1].match(/\d+/g);
                    if (numericArgs && numericArgs.length) page = numericArgs[numericArgs.length - 1];
                }
            }
            var url = new URL(window.location.href);
            if (page) {
                var param = control.getAttribute('data-page-param') || pager.getAttribute('data-page-param') || 'page';
                url.searchParams.set(param, page);
                return normalizeTargetUrl(url);
            }

            var form = control.closest('form');
            if (form) {
                var action = form.getAttribute('action') || window.location.href;
                url = new URL(action, window.location.href);
                var named = control.name || control.getAttribute('name');
                if (named && control.value) url.searchParams.set(named, control.value);
                var pageInput = form.querySelector('input[name="page"],input[name="pageNo"],input[name="currentPage"]');
                if (pageInput) url.searchParams.set(pageInput.name, pageInput.value);
                return normalizeTargetUrl(url);
            }
            return null;
        }

        function findSummary(pager) {
            var node = pager.nextElementSibling;
            for (var i = 0; node && i < 3; i++, node = node.nextElementSibling) {
                if (node.matches('.text-center.text-muted, .text-center.small, .small.text-muted')
                        && /^Trang\s+\d+/i.test((node.textContent || '').trim())) return node;
            }
            return null;
        }

        document.addEventListener('click', function (event) {
            var control = event.target && event.target.closest
                ? event.target.closest('a,button,input[type="button"],input[type="submit"]') : null;
            if (!control) return;
            var pager = paginationRoot(control);
            if (!pager) return;
            if (control.disabled || control.closest('.disabled') || control.getAttribute('aria-disabled') === 'true') {
                event.preventDefault();
                event.stopPropagation();
                return;
            }
            if (event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;

            var targetUrl;
            try { targetUrl = pageUrl(control, pager); } catch (ignore) { targetUrl = null; }
            if (!targetUrl) {
                // A type=button may already own an AJAX handler (for example the Serial modal).
                // Keep that handler alive; only suppress native anchor/form navigation.
                if (control.tagName === 'A' || control.type === 'submit') event.preventDefault();
                return;
            }
            if (targetUrl.origin !== window.location.origin
                    || targetUrl.pathname !== window.location.pathname) return;
            if (targetUrl.href === window.location.href) {
                event.preventDefault();
                event.stopPropagation();
                return;
            }

            event.preventDefault();
            event.stopPropagation();
            if (pendingByPager.get(pager)) return;

            var pagerIndex = allPaginationRoots(document).indexOf(pager);
            var table = previousTable(document, pager);
            var tables = Array.prototype.slice.call(document.querySelectorAll('table'));
            var tableIndex = table ? tables.indexOf(table) : -1;
            var collection = table ? null : previousCollection(document, pager);
            var collections = collection ? collectionCandidates(document) : [];
            var collectionIndex = collection ? collections.indexOf(collection) : -1;
            if (pagerIndex < 0 || (!table && !collection)) {
                console.warn('[GearZone pagination] Không xác định được bảng/danh sách tương ứng; giữ nguyên trang để tránh thay nhầm nội dung.');
                return;
            }
            var summary = findSummary(pager);
            var scrollY = window.scrollY || window.pageYOffset || 0;
            pendingByPager.set(pager, true);
            pager.setAttribute('aria-busy', 'true');

            fetch(targetUrl.href, {
                method: 'GET',
                credentials: 'same-origin',
                cache: 'no-store',
                headers: {'X-Requested-With': 'XMLHttpRequest', 'Accept': 'text/html'}
            }).then(function (response) {
                if (!response.ok) throw new Error('HTTP ' + response.status);
                return response.text();
            }).then(function (html) {
                var parsed = new DOMParser().parseFromString(html, 'text/html');
                var nextPagers = allPaginationRoots(parsed);
                var nextTables = Array.prototype.slice.call(parsed.querySelectorAll('table'));
                var nextPager = nextPagers[pagerIndex];
                var nextTable = table ? nextTables[tableIndex] : null;
                var nextCollection = null;
                if (collection) {
                    var nextCollections = collectionCandidates(parsed);
                    nextCollection = nextCollections[collectionIndex];
                }
                if (!nextPager || (table && !nextTable) || (collection && !nextCollection)) {
                    throw new Error('Không tìm thấy đúng bảng/danh sách và thanh phân trang trong phản hồi.');
                }

                var updatedContent = table || collection;
                if (table) {
                    var currentBodies = Array.prototype.slice.call(table.tBodies);
                    var nextBodies = Array.prototype.slice.call(nextTable.tBodies);
                    if (currentBodies.length && currentBodies.length === nextBodies.length) {
                        currentBodies.forEach(function (body, index) { body.innerHTML = nextBodies[index].innerHTML; });
                    } else {
                        table.innerHTML = nextTable.innerHTML;
                    }
                } else {
                    collection.innerHTML = nextCollection.innerHTML;
                }

                var newPager = nextPager.cloneNode(true);
                var nextSummary = findSummary(nextPager);
                var newSummary = nextSummary ? nextSummary.cloneNode(true) : null;
                pager.replaceWith(newPager);
                if (summary) {
                    if (newSummary) summary.replaceWith(newSummary);
                    else summary.remove();
                } else if (newSummary) {
                    newPager.insertAdjacentElement('afterend', newSummary);
                }

                applyFixedColumnGrid(updatedContent);
                translateVisibleStatuses(updatedContent);
                markRequiredFields(updatedContent);
                enhanceDataTables(updatedContent);
                normalizeTableRows(updatedContent);
                if (typeof window.bootstrap !== 'undefined') {
                    updatedContent.querySelectorAll('[data-bs-toggle="tooltip"]').forEach(function (node) {
                        window.bootstrap.Tooltip.getOrCreateInstance(node);
                    });
                }
                window.scrollTo(0, scrollY);
                updatedContent.dispatchEvent(new CustomEvent('gz:pagination-updated', {
                    bubbles: true, detail: {
                        content: updatedContent,
                        requestedPage: targetUrl.searchParams.get('page')
                            || targetUrl.searchParams.get('issuedPage')
                            || targetUrl.searchParams.get('claimsPage')
                            || targetUrl.searchParams.get('alertPage') || ''
                    }
                }));
            }).catch(function (error) {
                console.error('[GearZone pagination] Không thể cập nhật nội dung bằng AJAX:', error);
            }).finally(function () {
                pendingByPager.delete(pager);
                if (pager.isConnected) pager.removeAttribute('aria-busy');
            });
        }, true);
    })();

    /* GearZone global navigation UX: retain vertical position and expose Back-to-Top. */
    (function installGlobalNavigationUX() {
        var scrollKey = 'gz_scroll_restore:' + window.location.pathname;
        try { if ('scrollRestoration' in history) history.scrollRestoration = 'manual'; } catch (ignore) {}

        function rememberScroll() {
            try {
                sessionStorage.setItem(scrollKey, String(window.scrollY || window.pageYOffset || 0));
                sessionStorage.setItem('gz_scroll_restore_time', String(Date.now()));
            } catch (ignore) {}
        }

        // Delegated capture also covers pagination links created dynamically by JSP/JavaScript.
        document.addEventListener('click', function (event) {
            var target = event.target && event.target.closest ? event.target.closest('a,button,input[type="submit"]') : null;
            if (!target) return;
            var href = target.getAttribute('href') || '';
            var isPageLink = /(?:[?&])page(?:=|%3D)/i.test(href)
                || /(?:[?&])(?:page|tab)=/i.test(href)
                || target.matches('.pagination a, [data-page], [data-tab-link]');
            var isTabLink = /(?:[?&])tab=/i.test(href) || target.matches('[data-tab-link]');
            if (isPageLink || isTabLink) rememberScroll();
        }, true);

        // Capture form submissions (including status updates) before navigation.
        document.addEventListener('submit', function (event) {
            if (event.target && event.target.tagName === 'FORM') rememberScroll();
        }, true);

        function restoreScroll() {
            var saved = null;
            try {
                saved = sessionStorage.getItem(scrollKey);
                if (saved !== null) sessionStorage.removeItem(scrollKey);
            } catch (ignore) {}
            if (saved === null || saved === '') return;
            var y = Math.max(0, parseInt(saved, 10) || 0);
            var restore = function () {
                var maxY = Math.max(0, document.documentElement.scrollHeight - window.innerHeight);
                window.scrollTo(0, Math.min(y, maxY));
            };
            requestAnimationFrame(restore);
            window.setTimeout(restore, 80);
            window.setTimeout(restore, 240);
        }
        if (document.readyState === 'complete') restoreScroll();
        else window.addEventListener('load', restoreScroll, { once: true });
        window.addEventListener('pageshow', function (event) { if (event.persisted) restoreScroll(); });

        // One accessible floating control shared by all layouts that include the footer.
        if (!document.getElementById('gzBackToTop')) {
            var button = document.createElement('button');
            button.type = 'button';
            button.id = 'gzBackToTop';
            button.className = 'gz-back-to-top';
            var isCustomerPage = document.body.classList.contains('gz-user-page');
            if (isCustomerPage) {
                button.style.backgroundColor = '#ff4757';
                button.style.borderColor = '#ff4757';
                button.style.boxShadow = '0 5px 16px rgba(255, 71, 87, .25)';
                button.style.opacity = '0';
            }
            button.setAttribute('aria-label', '\u004c\u00ean \u0111\u1ea7u trang');
            button.setAttribute('title', '\u004c\u00ean \u0111\u1ea7u trang');
            button.textContent = '\u2191';
            button.addEventListener('mouseenter', function () {
                if (isCustomerPage && button.classList.contains('is-visible')) button.style.opacity = '1';
            });
            button.addEventListener('mouseleave', function () {
                if (isCustomerPage) button.style.opacity = button.classList.contains('is-visible') ? '.45' : '0';
            });
            button.addEventListener('click', function () {
                var startY = window.scrollY || window.pageYOffset || 0;
                var startedAt = null;
                var duration = 650;
                function easeOutCubic(progress) { return 1 - Math.pow(1 - progress, 3); }
                function step(timestamp) {
                    if (startedAt === null) startedAt = timestamp;
                    var progress = Math.min(1, (timestamp - startedAt) / duration);
                    window.scrollTo(0, Math.round(startY * (1 - easeOutCubic(progress))));
                    if (progress < 1) window.requestAnimationFrame(step);
                }
                window.requestAnimationFrame(step);
            });
            document.body.appendChild(button);
            var updateButton = function () {
                var pageHeight = Math.max(document.documentElement.scrollHeight, document.body.scrollHeight);
                var threshold = Math.min(400, Math.max(0, (pageHeight - window.innerHeight) * 0.5));
                var visible = (window.scrollY || window.pageYOffset || 0) > threshold;
                button.classList.toggle('is-visible', visible);
                if (isCustomerPage) button.style.opacity = visible ? '.45' : '0';
            };
            window.addEventListener('scroll', updateButton, { passive: true });
            window.addEventListener('resize', updateButton, { passive: true });
            updateButton();
        }
    })();

})();
