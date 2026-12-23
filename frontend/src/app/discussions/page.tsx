"use client";

import { useEffect, useMemo, useState } from "react";
import { useAuth } from "@/contexts/auth-context";
import { ApiClientError } from "@/lib/api-client";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader } from "@/components/ui/card";
import { EmptyState } from "@/components/ui/empty-state";
import {
  InputField,
  SelectField,
  TextareaField,
} from "@/components/ui/form-field";
import { PageHeader } from "@/components/ui/page-header";
import {
  formatCommentTime,
  getAllowedChannelTypes,
  getChannelComments,
  getChannelTypeLabel,
  loadSuggestedTargets,
  mergeCommentsOrdered,
  moderateChannelComment,
  openDiscussionChannel,
  postChannelComment,
  ROLE_LABELS,
  type ChannelType,
  type DiscussionChannel,
  type DiscussionComment,
  type SuggestedChannelTarget,
} from "./discussions";
import { subscribeChannelRealtime, type RealtimeStatus } from "./stomp-client";

export default function DiscussionsPage() {
  const { user } = useAuth();
  const userRole = user?.role;
  const allowedTypes = useMemo(
    () => (userRole ? getAllowedChannelTypes(userRole) : []),
    [userRole]
  );

  const [suggested, setSuggested] = useState<SuggestedChannelTarget[]>([]);
  const [channels, setChannels] = useState<DiscussionChannel[]>([]);
  const [activeChannelId, setActiveChannelId] = useState<number | null>(null);

  const [selectedType, setSelectedType] = useState<ChannelType>(
    allowedTypes[0]?.type ?? "PROJECT_TRILATERAL"
  );
  const [targetIdInput, setTargetIdInput] = useState("");
  const [openingChannel, setOpeningChannel] = useState(false);

  const [comments, setComments] = useState<DiscussionComment[]>([]);
  const [loadingComments, setLoadingComments] = useState(false);
  const [realtimeStatus, setRealtimeStatus] =
    useState<RealtimeStatus>("disconnected");
  const [draft, setDraft] = useState("");
  const [sending, setSending] = useState(false);
  const [moderatingComment, setModeratingComment] =
    useState<DiscussionComment | null>(null);
  const [moderationReason, setModerationReason] = useState("");
  const [moderationError, setModerationError] = useState("");
  const [moderatingBusy, setModeratingBusy] = useState(false);
  const [error, setError] = useState("");

  const canModerate = Boolean(
    user &&
    (user.role === "ADMIN" ||
      user.role === "LECTURER" ||
      user.permissions.includes("DISCUSSION_MODERATE"))
  );

  useEffect(() => {
    if (!userRole) return;
    let active = true;
    loadSuggestedTargets(userRole).then((items) => {
      if (active) setSuggested(items);
    });
    return () => {
      active = false;
    };
  }, [userRole]);

  const effectiveType = allowedTypes.some((t) => t.type === selectedType)
    ? selectedType
    : (allowedTypes[0]?.type ?? "PROJECT_TRILATERAL");

  const activeChannel = useMemo(
    () => channels.find((c) => c.id === activeChannelId) ?? null,
    [channels, activeChannelId]
  );

  useEffect(() => {
    if (activeChannelId === null) return;
    let active = true;
    getChannelComments(activeChannelId)
      .then((res) => {
        if (!active) return;
        setComments(mergeCommentsOrdered([], res.items ?? []));
        setError("");
      })
      .catch((err) => {
        if (!active) return;
        setError(
          err instanceof ApiClientError
            ? err.message
            : "Không thể tải danh sách bình luận."
        );
      })
      .finally(() => {
        if (active) setLoadingComments(false);
      });
    return () => {
      active = false;
    };
  }, [activeChannelId]);

  useEffect(() => {
    if (activeChannelId === null) return;
    return subscribeChannelRealtime({
      channelId: activeChannelId,
      onEvent: (event) => {
        if (event.channelId === activeChannelId && event.comment) {
          setComments((prev) => mergeCommentsOrdered(prev, [event.comment]));
        }
      },
      onStatusChange: setRealtimeStatus,
    });
  }, [activeChannelId]);

  async function handleOpenChannel(type: ChannelType, targetId: number) {
    if (openingChannel) return;
    setOpeningChannel(true);
    setError("");
    try {
      const opened = await openDiscussionChannel(type, targetId);
      setChannels((prev) =>
        prev.some((c) => c.id === opened.id) ? prev : [opened, ...prev]
      );
      setLoadingComments(true);
      setActiveChannelId(opened.id);
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể mở kênh thảo luận. Kiểm tra quyền truy cập hoặc mã đối tượng."
      );
    } finally {
      setOpeningChannel(false);
    }
  }

  async function handleOpenByForm(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    const id = Number(targetIdInput.trim());
    if (!Number.isInteger(id) || id <= 0) {
      setError("Vui lòng nhập mã đối tượng hợp lệ (số nguyên dương).");
      return;
    }
    await handleOpenChannel(effectiveType, id);
    setTargetIdInput("");
  }

  async function handleSendComment(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!activeChannel || sending) return;
    const text = draft.trim();
    if (!text) return;

    setSending(true);
    setError("");
    try {
      const created = await postChannelComment(activeChannel.id, text);
      setComments((prev) => mergeCommentsOrdered(prev, [created]));
      setDraft("");
    } catch (err) {
      setError(
        err instanceof ApiClientError
          ? err.message
          : "Gửi bình luận không thành công. Vui lòng thử lại."
      );
    } finally {
      setSending(false);
    }
  }

  async function handleConfirmModerate(e: React.FormEvent<HTMLFormElement>) {
    e.preventDefault();
    if (!moderatingComment || moderatingBusy) return;
    const reason = moderationReason.trim();
    if (!reason) {
      setModerationError("Vui lòng nhập lý do kiểm duyệt.");
      return;
    }

    setModeratingBusy(true);
    setModerationError("");
    setError("");
    try {
      const updated = await moderateChannelComment(
        moderatingComment.id,
        reason
      );
      setComments((prev) => mergeCommentsOrdered(prev, [updated]));
      setModeratingComment(null);
      setModerationReason("");
    } catch (err) {
      setModerationError(
        err instanceof ApiClientError
          ? err.message
          : "Không thể ẩn bình luận. Vui lòng thử lại."
      );
    } finally {
      setModeratingBusy(false);
    }
  }

  const currentTypeMeta = allowedTypes.find((t) => t.type === effectiveType);

  return (
    <div className="space-y-6">
      <PageHeader
        title="Thảo luận dự án"
        stats={[
          { label: "Kênh khả dụng", value: String(allowedTypes.length) },
          { label: "Kênh đã mở", value: String(channels.length) },
          { label: "Bình luận", value: String(comments.length) },
        ]}
      />

      {error && (
        <p
          role="alert"
          className="rounded-xl border border-red-200 bg-red-50 px-4 py-2.5 text-sm text-red-700"
        >
          {error}
        </p>
      )}

      <div className="grid gap-5 lg:grid-cols-[320px_1fr]">
        <div className="space-y-4">
          <Card>
            <CardHeader title="Mở kênh thảo luận" />
            <CardContent>
              <form onSubmit={handleOpenByForm} className="space-y-3">
                <SelectField
                  id="channelType"
                  label="Loại kênh"
                  value={effectiveType}
                  onChange={(e) =>
                    setSelectedType(e.target.value as ChannelType)
                  }
                >
                  {allowedTypes.map((meta) => (
                    <option key={meta.type} value={meta.type}>
                      {meta.label}
                    </option>
                  ))}
                </SelectField>

                <InputField
                  id="targetId"
                  type="number"
                  min={1}
                  label={currentTypeMeta?.targetLabel ?? "Mã đối tượng"}
                  placeholder="Nhập mã số..."
                  value={targetIdInput}
                  onChange={(e) => setTargetIdInput(e.target.value)}
                />

                <Button
                  type="submit"
                  variant="ocean"
                  loading={openingChannel}
                  className="w-full"
                >
                  Mở kênh
                </Button>
              </form>
            </CardContent>
          </Card>

          <Card>
            <CardHeader title="Danh sách kênh" />
            <CardContent className="space-y-2">
              {channels.map((ch) => {
                const selected = ch.id === activeChannelId;
                return (
                  <button
                    key={ch.id}
                    type="button"
                    onClick={() => {
                      if (ch.id !== activeChannelId) {
                        setLoadingComments(true);
                        setActiveChannelId(ch.id);
                      }
                    }}
                    className={`w-full rounded-xl border px-3.5 py-2.5 text-left transition-colors ${
                      selected
                        ? "border-ocean bg-ocean text-white"
                        : "border-border bg-surface text-foreground hover:bg-ocean-soft"
                    }`}
                  >
                    <p className="truncate text-sm font-semibold">{ch.title}</p>
                    <p
                      className={`mt-0.5 text-xs ${
                        selected ? "text-sky-100" : "text-muted"
                      }`}
                    >
                      {getChannelTypeLabel(ch.channelType)}
                    </p>
                  </button>
                );
              })}

              {suggested.length > 0 && (
                <div className="space-y-1.5 pt-2">
                  <p className="text-xs font-semibold text-muted">
                    Gợi ý theo tài khoản
                  </p>
                  {suggested.map((s) => (
                    <button
                      key={s.key}
                      type="button"
                      disabled={openingChannel}
                      onClick={() =>
                        handleOpenChannel(s.channelType, s.targetId)
                      }
                      className="w-full rounded-xl border border-dashed border-border bg-surface-muted/60 px-3 py-2 text-left text-xs transition-colors hover:border-ocean hover:bg-ocean-soft/60"
                    >
                      <p className="truncate font-semibold text-ocean-dark">
                        {s.label}
                      </p>
                      <p className="text-muted">
                        {getChannelTypeLabel(s.channelType)}
                      </p>
                    </button>
                  ))}
                </div>
              )}

              {channels.length === 0 && suggested.length === 0 && (
                <p className="py-4 text-center text-xs text-muted">
                  Chọn loại kênh và nhập mã đối tượng để bắt đầu thảo luận.
                </p>
              )}
            </CardContent>
          </Card>
        </div>

        <Card className="flex min-h-[520px] flex-col">
          {!activeChannel ? (
            <CardContent className="flex flex-1 items-center justify-center">
              <EmptyState title="Chọn hoặc mở một kênh thảo luận ở cột bên trái để xem hội thoại." />
            </CardContent>
          ) : (
            <>
              <CardHeader
                title={activeChannel.title}
                action={
                  <div className="flex flex-wrap items-center gap-2">
                    <span
                      className={`inline-flex items-center gap-1.5 rounded-full border px-2.5 py-0.5 text-xs font-medium ${
                        realtimeStatus === "connected"
                          ? "border-emerald-200 bg-emerald-50 text-emerald-800"
                          : realtimeStatus === "connecting"
                            ? "border-amber-200 bg-amber-50 text-amber-800"
                            : "border-border bg-surface-muted text-muted"
                      }`}
                    >
                      <span
                        className={`size-1.5 rounded-full ${
                          realtimeStatus === "connected"
                            ? "bg-emerald-500"
                            : realtimeStatus === "connecting"
                              ? "bg-amber-500"
                              : "bg-slate-400"
                        }`}
                      />
                      {realtimeStatus === "connected"
                        ? "Trực tuyến"
                        : realtimeStatus === "connecting"
                          ? "Đang kết nối"
                          : "Ngoại tuyến"}
                    </span>
                    <span className="inline-flex rounded-full bg-primary-soft px-3 py-1 text-xs font-semibold text-ocean-dark">
                      {getChannelTypeLabel(activeChannel.channelType)}
                    </span>
                  </div>
                }
              />

              <CardContent className="flex flex-1 flex-col gap-4">
                <div className="flex-1 space-y-3 overflow-y-auto pr-1">
                  {loadingComments ? (
                    <div className="space-y-3">
                      {[1, 2, 3].map((k) => (
                        <div
                          key={k}
                          className="h-16 animate-pulse rounded-xl bg-ocean-soft/70"
                        />
                      ))}
                    </div>
                  ) : comments.length === 0 ? (
                    <EmptyState title="Chưa có bình luận nào trong kênh này." />
                  ) : (
                    comments.map((comment) => {
                      const isMine = user?.id === comment.authorUserId;
                      return (
                        <article
                          key={comment.id}
                          className={`rounded-2xl border px-4 py-3 ${
                            comment.deleted
                              ? "border-border bg-surface-muted/60"
                              : isMine
                                ? "border-primary/40 bg-primary-soft/45"
                                : "border-border bg-surface"
                          }`}
                        >
                          <div className="flex flex-wrap items-center justify-between gap-2 text-xs">
                            <div className="flex items-center gap-2">
                              <span className="font-bold text-ocean-dark">
                                {comment.authorName}
                              </span>
                              {comment.authorRole && (
                                <span className="rounded-full bg-ocean-soft px-2 py-0.5 text-[11px] font-medium text-ocean">
                                  {ROLE_LABELS[comment.authorRole] ??
                                    comment.authorRole}
                                </span>
                              )}
                            </div>
                            <div className="flex items-center gap-2">
                              <time className="text-muted">
                                {formatCommentTime(comment.createdAt)}
                              </time>
                              {canModerate && !comment.deleted && (
                                <button
                                  type="button"
                                  onClick={() => {
                                    setModeratingComment(comment);
                                    setModerationReason("");
                                    setModerationError("");
                                  }}
                                  className="rounded-full border border-red-200 bg-red-50 px-2.5 py-0.5 text-[11px] font-semibold text-red-700 transition-colors hover:bg-red-100"
                                >
                                  Ẩn bình luận
                                </button>
                              )}
                            </div>
                          </div>

                          <p
                            className={`mt-2 whitespace-pre-wrap text-sm leading-relaxed ${
                              comment.deleted
                                ? "italic text-muted"
                                : "text-foreground"
                            }`}
                          >
                            {comment.content}
                          </p>
                          {comment.deleted && comment.moderationReason && (
                            <p className="mt-1 text-xs text-muted">
                              Lý do kiểm duyệt: {comment.moderationReason}
                            </p>
                          )}
                        </article>
                      );
                    })
                  )}
                </div>

                <form
                  onSubmit={handleSendComment}
                  className="flex items-end gap-2.5 border-t border-border pt-3"
                >
                  <textarea
                    aria-label="Nội dung bình luận"
                    rows={2}
                    maxLength={4000}
                    value={draft}
                    onChange={(e) => setDraft(e.target.value)}
                    placeholder="Nhập bình luận của bạn..."
                    className="flex-1 rounded-xl border border-border bg-surface px-3.5 py-2 text-sm text-foreground placeholder:text-muted/60 focus:border-primary focus:ring-2 focus:ring-primary/15 focus:outline-none"
                  />
                  <Button
                    type="submit"
                    loading={sending}
                    disabled={!draft.trim()}
                  >
                    Gửi bình luận
                  </Button>
                </form>
              </CardContent>
            </>
          )}
        </Card>
      </div>

      {moderatingComment && (
        <div
          role="dialog"
          aria-modal="true"
          aria-label="Kiểm duyệt ẩn bình luận"
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/45 p-4"
        >
          <form
            noValidate
            onSubmit={handleConfirmModerate}
            className="w-full max-w-md space-y-4 rounded-xl border border-border bg-surface p-6 shadow-lg"
          >
            <h3 className="text-base font-semibold text-foreground">
              Ẩn bình luận vi phạm
            </h3>
            <p className="rounded-lg bg-surface-muted px-3 py-2 text-xs text-muted">
              {moderatingComment.authorName}: &ldquo;{moderatingComment.content}
              &rdquo;
            </p>
            <TextareaField
              id="moderationReason"
              label="Lý do kiểm duyệt"
              required
              rows={3}
              maxLength={500}
              placeholder="Nhập lý do ẩn bình luận..."
              value={moderationReason}
              onChange={(e) => {
                setModerationReason(e.target.value);
                if (moderationError) setModerationError("");
              }}
              error={moderationError}
            />
            <div className="flex justify-end gap-2.5">
              <Button
                type="button"
                variant="outline"
                disabled={moderatingBusy}
                onClick={() => setModeratingComment(null)}
              >
                Hủy bỏ
              </Button>
              <Button type="submit" variant="danger" loading={moderatingBusy}>
                Xác nhận ẩn
              </Button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
