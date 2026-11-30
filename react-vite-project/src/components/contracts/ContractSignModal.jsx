import { useState } from "react";
import { useTranslation } from "react-i18next";
import Modal from "@/components/ui/Modal.jsx";
import SignaturePad from "@/components/ui/SignaturePad.jsx";
import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";
import { btnOutline, btnPrimary, dangerCard } from "@/styles/classes.js";
import { CONTRACT_PARTIES } from "./contractParties.js";

const ContractSignModal = ({ contract, party, onClose, onSigned }) => {
    const { t } = useTranslation();
    const [signatureFile, setSignatureFile] = useState(null);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [apiError, setApiError] = useState(null);

    const close = () => {
        if (!isSubmitting) onClose();
    };

    const submitSignature = async () => {
        if (!signatureFile) {
            setApiError(t("contrats.signatureRequired"));
            return;
        }
        setIsSubmitting(true);
        setApiError(null);
        try {
            const formData = new FormData();
            formData.append("file", signatureFile);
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
                <SignaturePad
                    id={`contract-signature-${contract.id}`}
                    label={t("contrats.signaturePrompt")}
                    onChange={setSignatureFile}
                />
                {apiError && (
                    <div className={`${dangerCard} rounded p-3`} role="alert">
                        {apiError}
                    </div>
                )}
                <div className="flex justify-end gap-3 border-t border-brand/20 pt-4">
                    <button type="button" className={btnOutline} onClick={close} disabled={isSubmitting}>
                        {t("confirmPanel.cancel")}
                    </button>
                    <button type="button" className={btnPrimary} onClick={submitSignature} disabled={isSubmitting}>
                        {isSubmitting ? t("contrats.submitting") : t("contrats.confirm")}
                    </button>
                </div>
            </div>
        </Modal>
    );
};

export default ContractSignModal;
