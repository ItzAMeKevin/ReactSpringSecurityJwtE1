import { useState } from "react";
import { useTranslation } from "react-i18next";
import { btnSmPrimary, cardItem, cardHighlighted, statusBadge, statusBadgeColor, textMuted } from "@/styles/classes.js";
import scrollIntoViewOnMount from "@/utils/scrollIntoViewOnMount.js";
import { getContractStateKey } from "@/dashboards/manager/contractStates.js";
import ContractGenerationModal from "./ContractGenerationModal.jsx";

const ContractListItem = ({ candidature, onContractGenerated, isHighlighted, onClearHighlight }) => {
    const { t } = useTranslation();
    const [isModalOpen, setIsModalOpen] = useState(false);
    const { student, jobOffer, status } = candidature;
    const isToGenerate = getContractStateKey(status) === "toGenerate";

    return (
        <article
            ref={isHighlighted ? scrollIntoViewOnMount : undefined}
            onClick={isHighlighted ? onClearHighlight : undefined}
            className={`${cardItem} flex flex-wrap items-center justify-between gap-3 ${isHighlighted ? cardHighlighted : ""}`}
        >
            <div>
                <p className="font-semibold text-main">{student?.firstName} {student?.lastName}</p>
                <p className={`${textMuted} text-sm`}>{jobOffer?.companyName} · {jobOffer?.title}</p>
            </div>
            <div className="flex items-center gap-3">
                <span className={`${statusBadge} ${statusBadgeColor(status)}`}>{t(`applicationStatuses.${status}`)}</span>
                <button type="button" onClick={() => { onClearHighlight?.(); setIsModalOpen(true); }} className={btnSmPrimary}>
                    {t(isToGenerate ? "contractGeneration.generateButton" : "contractGeneration.viewButton")}
                </button>
            </div>
            <ContractGenerationModal
                isOpen={isModalOpen}
                onClose={() => setIsModalOpen(false)}
                candidature={candidature}
                hasExistingContract={!isToGenerate}
                onSuccess={onContractGenerated}
            />
        </article>
    );
};

export default ContractListItem;
