import { useTranslation } from "react-i18next";
import { cardItem, cardHighlighted, interviewTypeBadgeColor, statusBadge, statusBadgeColor, textError, textMuted } from "@/styles/classes.js";
import scrollIntoViewOnMount from "@/utils/scrollIntoViewOnMount.js";
import ConfirmPanel from "@/components/ui/ConfirmPanel.jsx";
import { translateErrorKey } from "@/utils/apiError.js";
import { CANDIDATE_ACTIONS, OPEN_APPLICATION_STATUSES } from "@/dashboards/employer/candidateDecisionActions.js";
import useCandidateDecision from "@/dashboards/employer/useCandidateDecision.js";
import formatAddress from "@/utils/formatAddress.js";
import { formatSlotDate } from "@/utils/dateFormatting.js";

const formatTime = (time) => time?.slice(0, 5);

const InterviewCard = ({ interview, isHighlighted, onClearHighlight, onDecided }) => {
    const { t, i18n } = useTranslation();
    const isOnline = interview.type === "ONLINE";
    const fullName = `${interview.studentFirstName} ${interview.studentLastName}`;
    const isApplicationOpen = OPEN_APPLICATION_STATUSES.includes(interview.applicationStatus);
    const canDecide = interview.status === "ACCEPTED" && isApplicationOpen;
    const { action, current, isProcessing, errorKey, openAction, cancel, confirm } = useCandidateDecision({
        offerId: interview.offerId,
        cvId: interview.cvId,
        onDecided: (kind, nextStatus) => onDecided(interview.id, kind, nextStatus),
    });

    return (
        <div
            ref={isHighlighted ? scrollIntoViewOnMount : undefined}
            onClick={isHighlighted ? onClearHighlight : undefined}
            className={`${cardItem} ${isHighlighted ? cardHighlighted : ""}`}
        >
            <div className="flex flex-wrap items-start justify-between gap-2">
                <div className="min-w-0">
                    <p className="font-bold text-main">{interview.studentFirstName} {interview.studentLastName}</p>
                    <p className={`text-sm ${textMuted} break-all`}>{interview.studentEmail}</p>
                </div>
                <div className="flex flex-wrap gap-2">
                    <span className={`${statusBadge} ${statusBadgeColor(interview.status)}`}>
                        {t(`convocations.status.${interview.status}`)}
                    </span>
                    {!isApplicationOpen && interview.applicationStatus && (
                        <span className={`${statusBadge} ${statusBadgeColor(interview.applicationStatus)}`}>
                            {t([`employeurCandidats.statuts.${interview.applicationStatus}`, `applicationStatuses.${interview.applicationStatus}`], interview.applicationStatus)}
                        </span>
                    )}
                    <span className={`${statusBadge} ${interviewTypeBadgeColor(interview.type)}`}>
                        {t(isOnline ? "scheduleInterview.form.typeOnline" : "scheduleInterview.form.typeInPerson")}
                    </span>
                </div>
            </div>
            <p className="mt-2 text-sm">
                <span className="font-semibold">{t("employerInterviews.offer")} :</span> {interview.offerTitle}
            </p>
            <p className="mt-1 break-all text-sm">
                <span className="font-semibold">{t(isOnline ? "scheduleInterview.form.videoLink" : "scheduleInterview.form.address")} :</span>{" "}
                {isOnline ? (
                    <a href={interview.videoLink} target="_blank" rel="noreferrer" className="text-brand underline">{interview.videoLink}</a>
                ) : (
                    formatAddress(interview.address)
                )}
            </p>
            {interview.notes && <p className={`mt-1 whitespace-pre-line text-sm ${textMuted}`}>{interview.notes}</p>}
            <p className="mt-3 text-sm font-semibold">{t("scheduleInterview.slots.title")}</p>
            <ul className="mt-1 flex flex-col gap-1 text-sm">
                {interview.slots.map((slot) => (
                    <li
                        key={`${slot.date}-${slot.startTime}`}
                        className={`rounded px-2 py-1 ${slot.selected ? "bg-green-100 font-semibold" : "bg-mint-bg"}`}
                    >
                        {formatSlotDate(slot.date, i18n.language)} · {formatTime(slot.startTime)} – {formatTime(slot.endTime)}
                    </li>
                ))}
            </ul>
            {canDecide && (
                <div className="mt-3 flex flex-wrap gap-2">
                    {Object.entries(CANDIDATE_ACTIONS).map(([kind, { button, labelKey }]) => (
                        <button
                            key={kind}
                            type="button"
                            className={button}
                            onClick={(event) => { event.stopPropagation(); openAction(kind); }}
                            disabled={action !== null}
                        >
                            {t(labelKey)}
                        </button>
                    ))}
                </div>
            )}

            {current && (
                <ConfirmPanel
                    message={t(current.confirmKey, { nom: fullName })}
                    panelClass={current.panel}
                    confirmClass={current.button}
                    isProcessing={isProcessing}
                    onConfirm={confirm}
                    onCancel={cancel}
                />
            )}

            {errorKey && (
                <p className={`mt-2 text-sm ${textError}`} role="alert">
                    {translateErrorKey(errorKey, t, "employeurCandidats.erreurStatut")}
                </p>
            )}

            {interview.studentMessage && (
                <p className="mt-3 whitespace-pre-line text-sm">
                    <span className="font-semibold">{t("employerInterviews.studentMessage")} :</span> {interview.studentMessage}
                </p>
            )}
        </div>
    );
};

export default InterviewCard;
