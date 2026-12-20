#!/usr/bin/env bash
# ==============================================================================
# Full-stack End-to-End Smoke Verification Script (SON-18)
# Verifies Backend, Frontend, PostgreSQL, MinIO, and Kafka integration live.
# Usage: ./scripts/smoke-e2e.sh
# Optional env: BACKEND_URL=http://localhost:8080 FRONTEND_URL=http://localhost:3000
# ==============================================================================
set -euo pipefail

BACKEND_URL="${BACKEND_URL:-http://localhost:8080}"
FRONTEND_URL="${FRONTEND_URL:-http://localhost:3000}"

pass() { echo "[PASS] $1"; }
fail() { echo "[FAIL] $1" >&2; exit 1; }

extract_json() {
  local json="$1"
  local path="$2"
  python3 - "$json" "$path" <<'PY'
import json, sys
data = json.loads(sys.argv[1])
cur = data
for part in sys.argv[2].split("."):
    cur = cur[part]
print(cur)
PY
}

echo "=== Full-stack E2E Smoke Verification ==="
echo "Backend : ${BACKEND_URL}"
echo "Frontend: ${FRONTEND_URL}"

# 1. Backend & Frontend health checks
HEALTH_BODY=$(curl -fsS "${BACKEND_URL}/actuator/health")
echo "${HEALTH_BODY}" | grep -q '"status":"UP"' || fail "Backend actuator health is not UP: ${HEALTH_BODY}"
pass "1/6 Backend /actuator/health is UP"

FE_STATUS=$(curl -sS -o /dev/null -w "%{http_code}" "${FRONTEND_URL}")
[ "${FE_STATUS}" = "200" ] || fail "Frontend returned HTTP ${FE_STATUS} (expected 200)"
pass "1/6 Frontend ${FRONTEND_URL} returned HTTP 200"

# 2. Login all 4 seeded roles (UC01)
login_role() {
  local email="$1"
  local res
  res=$(curl -fsS -X POST "${BACKEND_URL}/api/v1/auth/login" \
    -H "Content-Type: application/json" \
    -d "{\"email\":\"${email}\",\"password\":\"Portal@123\"}")
  extract_json "${res}" "data.accessToken"
}

ADMIN_TOKEN=$(login_role "admin@portal.local")
ENTERPRISE_TOKEN=$(login_role "enterprise@portal.local")
LECTURER_TOKEN=$(login_role "lecturer@portal.local")
STUDENT_TOKEN=$(login_role "student@portal.local")
[ -n "${ADMIN_TOKEN}" ] && [ -n "${ENTERPRISE_TOKEN}" ] && [ -n "${LECTURER_TOKEN}" ] && [ -n "${STUDENT_TOKEN}" ] \
  || fail "One or more seeded role logins failed"
pass "2/6 All 4 seeded roles (admin, enterprise, lecturer, student) authenticated via JWT"

# 3. RBAC enforcement check
RBAC_STATUS=$(curl -sS -o /dev/null -w "%{http_code}" \
  -H "Authorization: Bearer ${STUDENT_TOKEN}" \
  "${BACKEND_URL}/api/v1/admin/audit-logs")
[ "${RBAC_STATUS}" = "403" ] || fail "Expected 403 for student accessing admin audit logs, got ${RBAC_STATUS}"
pass "3/6 RBAC enforcement blocked student from admin endpoint (HTTP 403)"

# 4. Academic data sync (UC19)
SYNC_RES=$(curl -fsS -X POST "${BACKEND_URL}/api/v1/admin/academic-sync?semester=2025-2026-HK1" \
  -H "Authorization: Bearer ${ADMIN_TOKEN}")
SYNC_STATUS=$(extract_json "${SYNC_RES}" "data.status")
[ "${SYNC_STATUS}" = "SUCCESS" ] || fail "Academic sync did not return SUCCESS: ${SYNC_RES}"
pass "4/6 Academic sync (UC19) succeeded for 2025-2026-HK1"

# 5. Async AuditLog query & CSV export (UC07, UC08)
sleep 1
AUDIT_RES=$(curl -fsS -H "Authorization: Bearer ${ADMIN_TOKEN}" "${BACKEND_URL}/api/v1/admin/audit-logs")
echo "${AUDIT_RES}" | grep -q '"success":true' || fail "Audit log query failed: ${AUDIT_RES}"
CSV_EXPORT=$(curl -fsS -H "Authorization: Bearer ${ADMIN_TOKEN}" "${BACKEND_URL}/api/v1/admin/audit-logs/export?format=CSV")
echo "${CSV_EXPORT}" | grep -q "Timestamp (UTC)" || fail "Audit log CSV export header missing"
pass "5/6 AuditLog query & CSV report export (UC07, UC08) verified"

# 6. MinIO Presigned Upload Ticket (SON-06)
PRESIGN_RES=$(curl -fsS -X POST "${BACKEND_URL}/api/v1/files/presign-upload" \
  -H "Content-Type: application/json" \
  -d '{"originalFilename":"smoke-proof.pdf","contentType":"application/pdf","sizeBytes":1024,"purpose":"ENTERPRISE_PROOF"}')
UPLOAD_URL=$(extract_json "${PRESIGN_RES}" "data.uploadUrl")
[ -n "${UPLOAD_URL}" ] || fail "Presigned upload URL missing: ${PRESIGN_RES}"
pass "6/6 MinIO presigned upload ticket generated successfully"

echo "=== ALL 6/6 E2E SMOKE CHECKS PASSED ==="
