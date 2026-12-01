import { useEffect, useState } from "react";
import { useOutletContext } from "react-router-dom";
import { useTranslation } from "react-i18next";
import DashboardSection from "@/components/layout/DashboardSection.jsx";
import Modal from "@/components/ui/Modal.jsx";
import useSharedNotifications from "@/hooks/useSharedNotifications.js";
import fetcher from "@/utils/fetcher.js";
import { getApiErrorKey } from "@/utils/apiError.js";
import { base64ToBlob, saveBlob } from "@/utils/downloadFile.js";
import { dangerCard } from "@/styles/classes.js";
import useHighlightWhenNotified from "@/hooks/useHighlightWhenNotified.js";
import ContractCard from "./ContractCard.jsx";
import ContractSignModal from "./ContractSignModal.jsx";

const contractBlob = (contract) => base64ToBlob(contract.content, contract.contentType);

const ContractSection = ({ party }) => {
    const { t } = useTranslation();
    const { refetch: refreshNotifications } = useSharedNotifications();
    const { contracts, onContractSigned } = useOutletContext();
    const { highlightProps } = useHighlightWhenNotified();
    const [busyContractId, setBusyContractId] = useState(null);
    const [downloadError, setDownloadError] = useState(null);
    const [preview, setPreview] = useState(null);
    const [signingContract, setSigningContract] = useState(null);

    useEffect(() => {
        if (!preview) return undefined;
        return () => URL.revokeObjectURL(preview.url);
    }, [preview]);

    const fetchLatestContract = async (contract) => {
        setBusyContractId(contract.id);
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
            contracts.updateById(latestContract.id, latestContract);
            return latestContract;
        } catch (error) {
            setDownloadError(error.message || t("errors.generic"));
            return null;
        } finally {
            setBusyContractId(null);
        }
    };

    const handleDownload = async (contract) => {
        const latestContract = await fetchLatestContract(contract);
        if (latestContract) saveBlob(contractBlob(latestContract), latestContract.fileName || "contrat-de-stage.pdf");
    };

    const handlePreview = async (contract) => {
        const latestContract = await fetchLatestContract(contract);
        if (latestContract) setPreview({ contract: latestContract, url: URL.createObjectURL(contractBlob(latestContract)) });
    };

    const handleSigned = (signedContract) => {
        onContractSigned(signedContract);
        void refreshNotifications();
        setSigningContract(null);
    };

    const previewTitle = preview && `${t("contrats.previewTitle")}: ${preview.contract.jobTitle}`;

    return (
        <>
            <DashboardSection
                title={t("contrats.title")}
                status={contracts.status}
                isEmpty={contracts.items.length === 0}
                loadingText={t("contrats.loading")}
                errorText={t("errors.generic")}
                emptyText={t("contrats.empty")}
            >
                {downloadError && (
                    <div className={`${dangerCard} rounded p-3`} role="alert">
                        {downloadError}
                    </div>
                )}
                {contracts.items.map((contract) => (
                    <ContractCard
                        key={contract.id}
                        contract={contract}
                        party={party}
                        isBusy={busyContractId === contract.id}
                        {...highlightProps("contract", contract.id)}
                        onPreview={handlePreview}
                        onDownload={handleDownload}
                        onSign={setSigningContract}
                    />
                ))}
            </DashboardSection>

            {preview && (
                <Modal title={previewTitle} onClose={() => setPreview(null)} widthClass="w-full max-w-5xl">
                    <iframe title={previewTitle} src={preview.url} className="h-[75vh] w-full rounded border border-gray-300" />
                </Modal>
            )}

            {signingContract && (
                <ContractSignModal
                    contract={signingContract}
                    party={party}
                    onClose={() => setSigningContract(null)}
                    onSigned={handleSigned}
                />
            )}
        </>
    );
};

export default ContractSection;
