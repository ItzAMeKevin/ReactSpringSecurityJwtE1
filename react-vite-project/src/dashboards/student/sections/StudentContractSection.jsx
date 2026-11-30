import { useState } from "react";
import { useOutletContext } from "react-router-dom";
import { useTranslation } from "react-i18next";
import DashboardSection from "@/components/layout/DashboardSection.jsx";
import Modal from "@/components/ui/Modal.jsx";
import SignaturePad from "@/components/ui/SignaturePad.jsx";
import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";
import { btnOutline, btnPrimary, cardItem, dangerCard } from "@/styles/classes.js";

const downloadContract = (contract) => {
    const bytes = Uint8Array.from(atob(contract.content), (character) => character.charCodeAt(0));
    const url = URL.createObjectURL(new Blob([bytes], { type: contract.contentType || "application/pdf" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = contract.fileName || "contrat-de-stage.pdf";
    document.body.appendChild(link);
    link.click();
    link.remove();
    window.setTimeout(() => URL.revokeObjectURL(url), 1000);
};

const createContractPreviewUrl = (contract) => {
    const bytes = Uint8Array.from(atob(contract.content), (character) => character.charCodeAt(0));
    return URL.createObjectURL(new Blob([bytes], { type: contract.contentType || "application/pdf" }));
};

const StudentContractSection = () => {
    const { t, i18n } = useTranslation();
    const { contracts, onContractSigned } = useOutletContext();
    const [selectedContract, setSelectedContract] = useState(null);
    const [signatureFile, setSignatureFile] = useState(null);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [apiError, setApiError] = useState(null);
    const [downloadError, setDownloadError] = useState(null);
    const [downloadingContractId, setDownloadingContractId] = useState(null);
    const [previewContract, setPreviewContract] = useState(null);
    const [previewUrl, setPreviewUrl] = useState(null);

    const closePreview = () => {
        setPreviewContract(null);
        setPreviewUrl((currentUrl) => {
            if (currentUrl) URL.revokeObjectURL(currentUrl);
            return null;
        });
    };

    const fetchLatestContract = async (contract) => {
        setDownloadingContractId(contract.id);
        setDownloadError(null);
        try {
            const response = await fetcher(`/notifications/contract/${contract.id}`, { cache: "no-store" });
            if (!response.ok) {
                throw new Error(t(await getApiErrorKey(response, "errors.generic")));
            }
            const latestContract = await response.json();
            if (!latestContract.content) {
                throw new Error(t("errors.generic"));
            }
            contracts.setItems((current) =>
                current.map((item) => item.id === latestContract.id ? latestContract : item)
            );
            return latestContract;
        } catch (error) {
            setDownloadError(error.message || t("errors.generic"));
            return null;
        } finally {
            setDownloadingContractId(null);
        }
    };

    const handleDownload = async (contract) => {
        const latestContract = await fetchLatestContract(contract);
        if (latestContract) downloadContract(latestContract);
    };

    const handlePreview = async (contract) => {
        const latestContract = await fetchLatestContract(contract);
        if (!latestContract) return;
        setPreviewUrl(createContractPreviewUrl(latestContract));
        setPreviewContract(latestContract);
    };

    const closeModal = () => {
        if (isSubmitting) return;
        setSelectedContract(null);
        setSignatureFile(null);
        setApiError(null);
    };

    const submitSignature = async () => {
        if (!signatureFile || !selectedContract) {
            setApiError(t("etudiantContrats.signatureRequired"));
            return;
        }

        setIsSubmitting(true);
        setApiError(null);
        try {
            const formData = new FormData();
            formData.append("file", signatureFile);
            const response = await fetcher(`/notifications/contract/${selectedContract.id}/sign`, {
                method: "POST",
                body: formData,
            });
            if (!response.ok) {
                throw new Error(t(await getApiErrorKey(response, "errors.generic")));
            }

            const updatedContract = await response.json();
            onContractSigned(updatedContract);
            setSelectedContract(null);
            setSignatureFile(null);
        } catch (error) {
            setApiError(error.message || t("errors.generic"));
        } finally {
            setIsSubmitting(false);
        }
    };

    return (
        <>
            <DashboardSection
                title={t("etudiant.nav.contracts")}
                status={contracts.status}
                isEmpty={contracts.items.length === 0}
                loadingText={t("etudiantContrats.loading")}
                errorText={t("errors.generic")}
                emptyText={t("etudiantContrats.empty")}
            >
                {contracts.items.map((contract) => (
                    <article key={contract.id} className={`${cardItem} space-y-3`}>
                        <div className="flex flex-wrap items-start justify-between gap-3">
                            <div>
                                <h2 className="font-semibold text-main">{contract.jobTitle}</h2>
                                <p className="text-sm text-gray-600">{contract.employerName}</p>
                                {contract.uploadedAt && (
                                    <p className="mt-1 text-xs text-gray-500">
                                        {t("etudiantContrats.received", {
                                            date: new Date(contract.uploadedAt).toLocaleDateString(i18n.language),
                                        })}
                                    </p>
                                )}
                            </div>
                            <span className={`rounded-full px-3 py-1 text-xs font-semibold ${contract.signedByStudent ? "bg-green-100 text-green-800" : "bg-amber-100 text-amber-900"}`}>
                                {t(contract.signedByStudent
                                    ? "etudiantContrats.signed"
                                    : contract.signedByManager
                                        ? "etudiantContrats.awaitingSignature"
                                        : "etudiantContrats.awaitingManagerSignature")}
                            </span>
                        </div>
                        <div className="flex flex-wrap gap-2">
                            <button
                                type="button"
                                className={btnOutline}
                                onClick={() => handlePreview(contract)}
                                disabled={downloadingContractId === contract.id}
                            >
                                {t("etudiantContrats.view")}
                            </button>
                            <button
                                type="button"
                                className={btnOutline}
                                onClick={() => handleDownload(contract)}
                                disabled={downloadingContractId === contract.id}
                            >
                                {downloadingContractId === contract.id
                                    ? t("etudiantContrats.downloading")
                                    : t("etudiantContrats.download")}
                            </button>
                            {!contract.signedByStudent && contract.signedByManager && (
                                <button
                                    type="button"
                                    className={btnPrimary}
                                    onClick={() => {
                                        setSelectedContract(contract);
                                        setApiError(null);
                                        setSignatureFile(null);
                                    }}
                                >
                                    {t("etudiantContrats.sign")}
                                </button>
                            )}
                        </div>
                    </article>
                ))}
            </DashboardSection>
            {downloadError && (
                <div className={`${dangerCard} mt-3 rounded p-3`} role="alert">
                    {downloadError}
                </div>
            )}

            {previewContract && previewUrl && (
                <Modal
                    title={`${t("etudiantContrats.previewTitle")}: ${previewContract.jobTitle}`}
                    onClose={closePreview}
                    widthClass="w-full max-w-5xl"
                >
                    <iframe
                        title={`${t("etudiantContrats.previewTitle")}: ${previewContract.jobTitle}`}
                        src={previewUrl}
                        className="h-[75vh] w-full rounded border border-gray-300"
                    />
                </Modal>
            )}

            {selectedContract && (
                <Modal title={t("etudiantContrats.signTitle")} onClose={closeModal} widthClass="w-full max-w-xl">
                    <div className="space-y-4">
                        <p className="text-sm text-gray-700">
                            {t("etudiantContrats.confirmSign", {
                                title: selectedContract.jobTitle,
                                company: selectedContract.employerName,
                            })}
                        </p>
                        <SignaturePad
                            id={`student-contract-signature-${selectedContract.id}`}
                            label={t("etudiantContrats.signaturePrompt")}
                            onChange={setSignatureFile}
                        />
                        {apiError && (
                            <div className={`${dangerCard} rounded p-3`} role="alert">
                                {apiError}
                            </div>
                        )}
                        <div className="flex justify-end gap-3 border-t border-brand/20 pt-4">
                            <button type="button" className={btnOutline} onClick={closeModal} disabled={isSubmitting}>
                                {t("confirmPanel.cancel")}
                            </button>
                            <button type="button" className={btnPrimary} onClick={submitSignature} disabled={isSubmitting}>
                                {isSubmitting ? t("etudiantContrats.submitting") : t("etudiantContrats.confirm")}
                            </button>
                        </div>
                    </div>
                </Modal>
            )}
        </>
    );
};

export default StudentContractSection;
