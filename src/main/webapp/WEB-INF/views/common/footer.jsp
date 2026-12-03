<%@ page contentType="text/html;charset=UTF-8" language="java" %>
        </main>
    </div>
</div>

<!-- Accessible Confirmation Modal -->
<div id="pfConfirmModal" class="pf-modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="pfConfirmTitle">
    <div class="pf-modal">
        <h2 id="pfConfirmTitle">Confirm Action</h2>
        <p id="pfConfirmMessage">Are you sure you want to proceed?</p>
        <div class="form-actions">
            <button type="button" id="pfConfirmCancel" class="btn btn-secondary btn-sm">Cancel</button>
            <button type="button" id="pfConfirmProceed" class="btn btn-danger btn-sm">Confirm</button>
        </div>
    </div>
</div>

<!-- Accessible Content Rejection Modal -->
<div id="pfRejectModal" class="pf-modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="pfRejectTitle">
    <div class="pf-modal">
        <h2 id="pfRejectTitle">Reject Submission</h2>
        <p>Provide a concise editorial reason visible to the author.</p>
        <div class="form-group">
            <label for="pfRejectReasonInput" class="form-label">Rejection Reason</label>
            <textarea id="pfRejectReasonInput" class="form-control" maxlength="250"></textarea>
        </div>
        <div class="form-actions">
            <button type="button" id="pfRejectCancel" class="btn btn-secondary btn-sm">Cancel</button>
            <button type="button" id="pfRejectSubmit" class="btn btn-danger btn-sm">Reject Article</button>
        </div>
    </div>
</div>

<script src="${pageContext.request.contextPath}/assets/js/app.js" defer></script>
</body>
</html>
