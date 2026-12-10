export type SystemStatus =
  | "PENDING_VERIFICATION"
  | "DRAFT"
  | "IN_PROGRESS"
  | "INVITATION_PENDING"
  | "GRADE_DRAFT"
  | "VERIFIED"
  | "ACTIVE"
  | "PUBLISHED"
  | "RECEIVED"
  | "APPROVED"
  | "GRADE_PUBLISHED"
  | "NEED_MORE_INFO"
  | "NEEDS_REVISION"
  | "SUBMITTED"
  | "REJECTED"
  | "LOCKED"
  | "CLOSED"
  | "OVERDUE";

type BadgeTone = "amber" | "emerald" | "sky" | "red";

const STATUS_MAP: Record<SystemStatus, { label: string; tone: BadgeTone }> = {
  PENDING_VERIFICATION: { label: "Chờ xác minh", tone: "amber" },
  DRAFT: { label: "Bản nháp", tone: "amber" },
  IN_PROGRESS: { label: "Đang thực hiện", tone: "amber" },
  INVITATION_PENDING: { label: "Chờ phản hồi", tone: "amber" },
  GRADE_DRAFT: { label: "Chưa công bố điểm", tone: "amber" },

  VERIFIED: { label: "Đã xác minh", tone: "emerald" },
  ACTIVE: { label: "Đang hoạt động", tone: "emerald" },
  PUBLISHED: { label: "Đang công khai", tone: "emerald" },
  RECEIVED: { label: "Đã tiếp nhận", tone: "emerald" },
  APPROVED: { label: "Đạt nghiệm thu", tone: "emerald" },
  GRADE_PUBLISHED: { label: "Đã công bố điểm", tone: "emerald" },

  NEED_MORE_INFO: { label: "Yêu cầu bổ sung", tone: "sky" },
  NEEDS_REVISION: { label: "Cần chỉnh sửa", tone: "sky" },
  SUBMITTED: { label: "Đã nộp bài", tone: "sky" },

  REJECTED: { label: "Từ chối", tone: "red" },
  LOCKED: { label: "Đã khóa", tone: "red" },
  CLOSED: { label: "Đã đóng", tone: "red" },
  OVERDUE: { label: "Quá hạn", tone: "red" },
};

const TONE_CLASSES: Record<BadgeTone, { pill: string; dot: string }> = {
  amber: {
    pill: "bg-amber-50 text-amber-800 border-amber-200",
    dot: "bg-amber-500",
  },
  emerald: {
    pill: "bg-emerald-50 text-emerald-800 border-emerald-200",
    dot: "bg-emerald-500",
  },
  sky: {
    pill: "bg-sky-50 text-sky-800 border-sky-200",
    dot: "bg-sky-500",
  },
  red: {
    pill: "bg-red-50 text-red-800 border-red-200",
    dot: "bg-red-500",
  },
};

export function StatusBadge({ status }: { status: SystemStatus }) {
  const config = STATUS_MAP[status];
  const tone = TONE_CLASSES[config.tone];

  return (
    <span
      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-medium ${tone.pill}`}
    >
      <span className={`h-1.5 w-1.5 rounded-full ${tone.dot}`} />
      {config.label}
    </span>
  );
}
