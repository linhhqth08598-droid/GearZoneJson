<%@page contentType="text/html" pageEncoding="UTF-8"%>
<%@ taglib uri="jakarta.tags.core" prefix="c" %>
<%-- Dùng chung: <jsp:include page="/views/components/pagination.jsp"><jsp:param name="url" value="/admin/reviews"/></jsp:include>
     Cần request attribute "pagination" (fourSome.util.PaginationUtil). --%>
<c:set var="paginationPageParam" value="${empty param.pageParam ? 'page' : param.pageParam}"/>
<c:if test="${pagination.totalPages > 1}">
    <nav class="mt-3">
        <ul class="pagination justify-content-center mb-0">
            <c:url var="prevUrl" value="${param.url}"><c:param name="${paginationPageParam}" value="${pagination.currentPage - 1}"/></c:url>
            <li class="page-item ${pagination.hasPrevious() ? '' : 'disabled'}"><a class="page-link" href="${prevUrl}">&laquo; Trước</a></li>
            <c:if test="${pagination.currentPage > 4}">
                <c:url var="firstUrl" value="${param.url}"><c:param name="${paginationPageParam}" value="1"/></c:url>
                <li class="page-item"><a class="page-link" href="${firstUrl}">1</a></li>
                <c:if test="${pagination.currentPage > 5}"><li class="page-item disabled"><span class="page-link">…</span></li></c:if>
            </c:if>
            <c:forEach begin="${pagination.currentPage > 3 ? pagination.currentPage - 2 : 1}" end="${pagination.currentPage + 2 < pagination.totalPages ? pagination.currentPage + 2 : pagination.totalPages}" var="p">
                <c:url var="pUrl" value="${param.url}"><c:param name="${paginationPageParam}" value="${p}"/></c:url>
                <li class="page-item ${p == pagination.currentPage ? 'active' : ''}"><a class="page-link" href="${pUrl}">${p}</a></li>
            </c:forEach>
            <c:if test="${pagination.currentPage < pagination.totalPages - 3}">
                <c:if test="${pagination.currentPage < pagination.totalPages - 4}"><li class="page-item disabled"><span class="page-link">…</span></li></c:if>
                <c:url var="lastUrl" value="${param.url}"><c:param name="${paginationPageParam}" value="${pagination.totalPages}"/></c:url>
                <li class="page-item"><a class="page-link" href="${lastUrl}">${pagination.totalPages}</a></li>
            </c:if>
            <c:url var="nextUrl" value="${param.url}"><c:param name="${paginationPageParam}" value="${pagination.currentPage + 1}"/></c:url>
            <li class="page-item ${pagination.hasNext() ? '' : 'disabled'}"><a class="page-link" href="${nextUrl}">Sau &raquo;</a></li>
        </ul>
    </nav>
    <div class="text-center text-muted small mt-2">Trang ${pagination.currentPage}/${pagination.totalPages} - ${pagination.totalItems} mục</div>
</c:if>
