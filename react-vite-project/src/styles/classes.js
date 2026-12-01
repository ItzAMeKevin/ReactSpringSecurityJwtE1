// ── Buttons ───────────────────────────────────────────────────────────────────

/** Large primary button — used in employer/form pages */
export const btnPrimary = "bg-brand text-white px-4 border border-black py-2 hover:shadow-md hover:shadow-brand rounded hover:bg-brand-soft transition-colors duration-300";

/** Small primary button — used in CV/offer list items */
export const btnSmPrimary = "bg-brand text-white text-sm font-medium py-1.5 px-3 border border-black py-2 hover:shadow-md hover:shadow-brand rounded-md hover:bg-brand-hover transition-colors disabled:opacity-50 disabled:cursor-not-allowed";

/** Accept / upload button (small) — used in manager and student pages */
export const btnAccept = "bg-accept text-white text-sm font-bold py-1.5 px-3 border border-black py-2 hover:shadow-md hover:shadow-accept rounded-md hover:bg-accept-hover transition-colors disabled:opacity-60";

/** Accept / upload button (large) — used in student upload page */
export const btnAcceptLg = "bg-brand text-white font-bold text-lg py-2 px-4 border border-black py-2 hover:shadow-md hover:shadow-brand rounded-md hover:bg-brand-hover transition-colors disabled:opacity-60";

/** Outlined brand button — used in modals (cancel actions) */
export const btnOutline = "border border-brand text-black px-4 py-2 rounded hover:bg-mint-bg transition-colors";

/** Primary action button inside modals (publish, confirm) */
export const btnModalPrimary = "bg-brand text-white text-sm font-medium px-4 py-2 rounded hover:bg-brand-soft transition-colors disabled:opacity-50";

/** Refuse / decline button (small) — used for destructive reject actions */
export const btnRefuse = "bg-red-700 text-white text-sm font-bold py-1.5 px-3 border border-black py-2 hover:shadow-md hover:shadow-mint rounded-md hover:bg-red-800 transition-colors disabled:opacity-60";

// ── Cards ─────────────────────────────────────────────────────────────────────

/** CV / offer list item card */
export const cardItem = "rounded-xl border border-brand/20 bg-white/40 px-4 py-3 transition-all duration-500";

/** Blue circle with a white number (same look as the dashboard menu counts), e.g. next to "Voir les candidats" */
export const countBadge = "inline-flex min-w-7 items-center justify-center rounded-full bg-brand px-2 py-0.5 text-center text-xs font-bold text-white";

/** Highlight for a card targeted by a notification */
export const cardHighlighted = "bg-yellow-100 border-yellow-400 shadow-lg shadow-yellow-200";

// ── Status badges ─────────────────────────────────────────────────────────────

/** Base shape of a status badge (CV / offer) */
export const statusBadge = "shrink-0 text-xs font-semibold px-2 py-0.5 rounded-full";

/** Badge colors by status (CVs, offers, applications) */
const STATUS_COLORS = {
    PENDING: "bg-yellow-100 text-yellow-800",
    ACCEPTED: "bg-green-100 text-green-800",
    DECLINED: "bg-red-100 text-red-800",
    FILLED: "bg-purple-100 text-purple-800",
    EXPIRED: "bg-gray-100 text-gray-600",
    PENDING_INTERVIEW: "bg-yellow-100 text-yellow-800",
    INTERVIEW_SCHEDULED: "bg-indigo-100 text-indigo-800",
    INTERVIEW_COMPLETED: "bg-cyan-100 text-cyan-800",
    HIRE_PENDING: "bg-orange-100 text-orange-800",
    AWAITING_CONTRACT: "bg-blue-100 text-blue-800",
    AWAITING_SIGNATURES: "bg-blue-100 text-blue-800",
    CONTRACT_SIGNED: "bg-emerald-100 text-emerald-800",
    WORKING: "bg-teal-100 text-teal-800",
    COMPLETED: "bg-gray-200 text-gray-800",
};

export const statusBadgeColor = (status) => STATUS_COLORS[status] ?? "bg-gray-100 text-gray-700";

/** Badge colors by interview type */
export const interviewTypeBadgeColor = (type) => ({
    ONLINE: "bg-blue-100 text-blue-800",
    IN_PERSON: "bg-purple-100 text-purple-800",
})[type] ?? "bg-gray-100 text-gray-700";

// ── Layout ────────────────────────────────────────────────────────────────────

/** Full-page wrapper for all dashboard pages */
export const pageWrapper = "relative min-h-screen overflow-hidden bg-mint-bg";

/** Inner content column for all dashboard pages */
export const pageInner = "flex flex-col items-center gap-4 pt-20 pb-20 px-4";

// ── Typography ────────────────────────────────────────────────────────────────

/** Page title (h1) */
export const pageTitle = "text-2xl font-bold text-main";

/** Section title (h2) with bottom divider */
export const sectionTitle = "text-xl font-bold text-main mb-4 pb-2 border-b border-brand/20";

/** Secondary / status text */
export const textMuted = "text-main/70";

export const textBold = "text-red-700 font-semibold";

/** Error feedback text */
export const textError = "text-red-700";

/** Success feedback text */
export const textSuccess = "text-green-700";

/** Success toast / popup card colors */
export const successCard = "border border-green-200 bg-green-50 text-green-800";
export const dangerCard = "border border-red-200 bg-red-50 text-red-800";

// ── Forms ─────────────────────────────────────────────────────────────────────

/** Standard text input / select / textarea */
export const inputField = "w-full border border-brand rounded py-2 px-3 focus:outline-none focus:ring-2 focus:ring-brand";

// ── Text / link buttons ────────────────────────────────────────────────────────

/** Inline brand link button (e.g. "Respond →", "View details") */
export const btnTextLink = "text-brand hover:underline font-semibold text-sm transition-colors";

/** Underlined toggle button (e.g. "Read more / Show less") */
export const btnTextUnderline = "text-sm font-medium text-main underline underline-offset-2 hover:text-main/80 cursor-pointer";

/** Inline edit action button */
export const btnTextEdit = "text-blue-600 hover:text-blue-800 text-sm font-medium";

/** Inline delete action button */
export const btnTextDelete = "text-red-600 hover:text-red-800 text-sm font-medium";

/** Inline success/positive action button */
export const btnTextSuccess = "text-green-600 hover:text-green-800 font-semibold text-sm transition-colors";
