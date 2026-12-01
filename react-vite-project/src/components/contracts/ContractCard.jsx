import { useTranslation } from "react-i18next";
import scrollIntoViewOnMount from "@/utils/scrollIntoViewOnMount.js";
import { btnOutline, btnPrimary, cardItem, cardHighlighted, statusBadge, statusBadgeColor, textMuted } from "@/styles/classes.js";
import { CONTRACT_PARTIES } from "./contractParties.js";

const statusKey = (hasSigned, contract) => {
    if (contract.status === "SIGNED") return "contrats.fullySigned";
    if (hasSigned) return "contrats.signed";
    return contract.signedByManager ? "contrats.awaitingSignature" : "contrats.awaitingManagerSignature";
};

const ContractCard = ({ contract, party, isBusy, isHighlighted, onClearHighlight, onPreview, onDownload, onSign }) => {
    const { t, i18n } = useTranslation();
    const { hasSigned, counterpart } = CONTRACT_PARTIES[party];
    const isSigned = hasSigned(contract);
    const canSign = !isSigned && contract.signedByManager;

    return (
        <article
            ref={isHighlighted ? scrollIntoViewOnMount : undefined}
            onClick={isHighlighted ? onClearHighlight : undefined}
            className={`${cardItem} space-y-3 ${isHighlighted ? cardHighlighted : ""}`}
        >
            <div className="flex flex-wrap items-start justify-between gap-3">
                <div>
                    <h2 className="font-semibold text-main">{contract.jobTitle}</h2>
                    <p className={`${textMuted} text-sm`}>{counterpart(contract)}</p>
                    {contract.uploadedAt && (
                        <p className={`${textMuted} mt-1 text-xs`}>
                            {t("contrats.received", { date: new Date(contract.uploadedAt).toLocaleDateString(i18n.language) })}
                        </p>
                    )}
                </div>
                <span className={`${statusBadge} ${statusBadgeColor(isSigned ? "CONTRACT_SIGNED" : "AWAITING_SIGNATURES")}`}>
                    {t(statusKey(isSigned, contract))}
                </span>
            </div>
            <div className="flex flex-wrap gap-2">
                <button type="button" className={btnOutline} onClick={() => onPreview(contract)} disabled={isBusy}>
                    {t("contrats.view")}
                </button>
                <button type="button" className={btnOutline} onClick={() => onDownload(contract)} disabled={isBusy}>
                    {isBusy ? t("contrats.downloading") : t("contrats.download")}
                </button>
                {canSign && (
                    <button type="button" className={btnPrimary} onClick={() => onSign(contract)}>
                        {t("contrats.sign")}
                    </button>
                )}
            </div>
        </article>
    );
};

export default ContractCard;
