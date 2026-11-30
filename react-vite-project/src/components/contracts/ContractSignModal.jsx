import { useState } from "react";
import { useTranslation } from "react-i18next";
import Modal from "@/components/ui/Modal.jsx";
import SignaturePad from "@/components/ui/SignaturePad.jsx";
import useSavedSignature from "@/hooks/useSavedSignature.js";
import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";
import { btnOutline, btnPrimary, dangerCard, textMuted } from "@/styles/classes.js";
import { CONTRACT_PARTIES } from "./contractParties.js";

const ContractSignModal = ({ contract, party, onClose, onSigned }) => {
    const { t } = useTranslation();
    const savedSignature = useSavedSignature();
    const [wantsSavedSignature, setWantsSavedSignature] = useState(true);
    const [signatureFile, setSignatureFile] = useState(null);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [apiError, setApiError] = useState(null);

    const hasSavedSignature = savedSignature.status === "existing";
    const usesSavedSignature = hasSavedSignature && wantsSavedSignature;

    const chooseSavedSignature = (wantsSaved) => {
        setWantsSavedSignature(wantsSaved);
        setSignatureFile(null);
    };

    const close = () => {
        if (!isSubmitting) onClose();
    };

    const selectedSignature = () =>
        usesSavedSignature
            ? new File([savedSignature.blob], "signature.png", { type: savedSignature.blob.type || "image/png" })
            : signatureFile;

    const submitSignature = async () => {
        const file = selectedSignature();
        if (!file) {
            setApiError(t("contrats.signatureRequired"));
            return;
        }
        setIsSubmitting(true);
        setApiError(null);
        try {
            const formData = new FormData();
            formData.append("file", file);
            const response = await fetcher(`/notifications/contract/${contract.id}/sign`, {
                method: "POST",
                body: formData,
            });
            if (!response.ok) {
                throw new Error(t(await getApiErrorKey(response, "errors.generic")));
            }
            onSigned(await response.json());
        } catch (error) {
            setApiError(error.message || t("errors.generic"));
            setIsSubmitting(false);
        }
    };

    return (
        <Modal title={t("contrats.signTitle")} onClose={close} widthClass="w-full max-w-xl">
            <div className="space-y-4">
                <p className="text-sm text-main">
                    {t("contrats.confirmSign", {
                        title: contract.jobTitle,
                        counterpart: CONTRACT_PARTIES[party].counterpart(contract),
                    })}
                </p>
                {savedSignature.status === "loading" && (
                    <p className={`${textMuted} text-sm`} role="status">{t("contrats.checkingSignature")}</p>
                )}
                {hasSavedSignature && (
                    <div className="flex flex-wrap gap-4 text-sm text-main" role="radiogroup">
                        <label className="flex items-center gap-2">
                            <input type="radio" checked={wantsSavedSignature} onChange={() => chooseSavedSignature(true)} />
                            {t("contrats.useSavedSignature")}
                        </label>
                        <label className="flex items-center gap-2">
                            <input type="radio" checked={!wantsSavedSignature} onChange={() => chooseSavedSignature(false)} />
                            {t("contrats.drawNewSignature")}
                        </label>
                    </div>
                )}
                {usesSavedSignature && savedSignature.url && (
                    <img
                        src={savedSignature.url}
                        alt={t("maSignature.previewAlt")}
                        className="h-24 max-w-full rounded border border-gray-200 bg-white object-contain p-2"
                    />
                )}
                {savedSignature.status !== "loading" && !usesSavedSignature && (
                    <SignaturePad
                        id={`contract-signature-${contract.id}`}
                        label={t("contrats.signaturePrompt")}
                        onChange={setSignatureFile}
                    />
                )}
                {apiError && (
                    <div className={`${dangerCard} rounded p-3`} role="alert">
                        {apiError}
                    </div>
                )}
                <div className="flex justify-end gap-3 border-t border-brand/20 pt-4">
                    <button type="button" className={btnOutline} onClick={close} disabled={isSubmitting}>
                        {t("confirmPanel.cancel")}
                    </button>
                    <button
                        type="button"
                        className={btnPrimary}
                        onClick={submitSignature}
                        disabled={isSubmitting || savedSignature.status === "loading"}
                    >
                        {isSubmitting ? t("contrats.submitting") : t("contrats.confirm")}
                    </button>
                </div>
            </div>
        </Modal>
    );
};

export default ContractSignModal;
