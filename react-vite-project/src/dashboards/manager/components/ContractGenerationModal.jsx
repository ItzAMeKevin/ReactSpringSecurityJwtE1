import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import fetcher from '@/utils/fetcher.js';
import { getApiErrorKey } from '@/utils/apiError.js';
import useSharedNotifications from '@/hooks/useSharedNotifications.js';
import { base64ToBlob, saveBlob } from '@/utils/downloadFile.js';
import Modal from '@/components/ui/Modal.jsx';
import SignaturePad from '@/components/ui/SignaturePad.jsx';
import useSavedSignature from '@/hooks/useSavedSignature.js';
import { btnOutline, btnPrimary, dangerCard } from '@/styles/classes.js';

const pdfBlob = (contract) => base64ToBlob(contract.content, contract.contentType);

const ContractGenerationModal = ({ isOpen, onClose, candidature, hasExistingContract, onSuccess }) => {
    const { t } = useTranslation();
    const { refetch: refreshNotifications } = useSharedNotifications();
    const [stage, setStage] = useState('generate');
    const [isLoading, setIsLoading] = useState(false);
    const [apiError, setApiError] = useState(null);
    const savedSignature = useSavedSignature(isOpen);
    const [signatureFile, setSignatureFile] = useState(null);
    const [generatedContract, setGeneratedContract] = useState(null);
    const [contractPreviewUrl, setContractPreviewUrl] = useState(null);
    const [isContractPreviewOpen, setIsContractPreviewOpen] = useState(false);

    useEffect(() => {
        if (!contractPreviewUrl) return undefined;
        return () => URL.revokeObjectURL(contractPreviewUrl);
    }, [contractPreviewUrl]);

    useEffect(() => {
        if (!isOpen) return undefined;

        let isActive = true;
        setStage(hasExistingContract ? 'review' : 'generate');
        setIsLoading(false);
        setApiError(null);
        setSignatureFile(null);
        setGeneratedContract(null);
        setContractPreviewUrl(null);
        setIsContractPreviewOpen(false);

        if (hasExistingContract) {
            const loadContract = async () => {
                try {
                    const response = await fetcher(
                        `/gestionnaire/contract/application/${candidature.id}`,
                        { cache: 'no-store' },
                    );
                    if (!response.ok) {
                        throw new Error(t(await getApiErrorKey(response, 'contractGeneration.errors.generic')));
                    }
                    const contract = await response.json();
                    if (!contract.content) {
                        throw new Error(t('contractGeneration.errors.generic'));
                    }
                    if (isActive) setGeneratedContract(contract);
                } catch (error) {
                    if (isActive) {
                        setApiError(error.message || t('contractGeneration.errors.generic'));
                    }
                }
            };
            void loadContract();
        }
        return () => {
            isActive = false;
        };
    }, [isOpen, hasExistingContract, candidature?.id, t]);

    const fetchLatestContract = async () => {
        if (!generatedContract) return null;
        const response = await fetcher(`/gestionnaire/contract/${generatedContract.id}`, { cache: 'no-store' });
        if (!response.ok) {
            throw new Error(t(await getApiErrorKey(response, 'contractGeneration.errors.generic')));
        }
        const latestContract = await response.json();
        if (!latestContract.content) {
            throw new Error(t('contractGeneration.errors.generic'));
        }
        setGeneratedContract(latestContract);
        return latestContract;
    };

    const handleGenerate = async () => {
        setApiError(null);
        setIsLoading(true);
        try {
            const response = await fetcher('/gestionnaire/contract/create', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(candidature),
            });
            if (!response.ok) {
                throw new Error(t(await getApiErrorKey(response, 'contractGeneration.errors.generic')));
            }

            const contract = await response.json();
            if (!contract.content) {
                throw new Error(t('contractGeneration.errors.generic'));
            }
            setGeneratedContract(contract);
            setStage('review');
            onSuccess?.(candidature.id);
            void refreshNotifications();
        } catch (error) {
            setApiError(error.message || t('contractGeneration.errors.generic'));
        } finally {
            setIsLoading(false);
        }
    };

    const handlePreview = async () => {
        setApiError(null);
        setIsLoading(true);
        try {
            const latestContract = await fetchLatestContract();
            if (!latestContract) return;
            setContractPreviewUrl(URL.createObjectURL(pdfBlob(latestContract)));
            setIsContractPreviewOpen(true);
        } catch (error) {
            setApiError(error.message || t('contractGeneration.errors.generic'));
        } finally {
            setIsLoading(false);
        }
    };

    const handleDownload = async () => {
        setApiError(null);
        setIsLoading(true);
        try {
            const latestContract = await fetchLatestContract();
            if (!latestContract) return;
            saveBlob(pdfBlob(latestContract), latestContract.fileName || 'contrat-de-stage.pdf');
        } catch (error) {
            setApiError(error.message || t('contractGeneration.errors.generic'));
        } finally {
            setIsLoading(false);
        }
    };

    const handleSign = async () => {
        setApiError(null);
        setIsLoading(true);
        try {
            if (savedSignature.status === 'error' || savedSignature.status === 'loading') {
                throw new Error(t('contractGeneration.errors.signatureLoad'));
            }

            if (savedSignature.status === 'missing') {
                if (!signatureFile) {
                    throw new Error(t('contractGeneration.errors.signatureRequired'));
                }
                await savedSignature.save(signatureFile).catch(() => {
                    throw new Error(t('contractGeneration.errors.signatureSave'));
                });
            }

            const response = await fetcher(`/gestionnaire/contract/${generatedContract.id}/sign`, {
                method: 'POST',
            });
            if (!response.ok) {
                throw new Error(t(await getApiErrorKey(response, 'contractGeneration.errors.generic')));
            }

            const signedContract = await response.json();
            setGeneratedContract(signedContract);
            setStage('review');
            setSignatureFile(null);
            setContractPreviewUrl(URL.createObjectURL(pdfBlob(signedContract)));
            setIsContractPreviewOpen(true);
            void refreshNotifications();
        } catch (error) {
            setApiError(error.message || t('contractGeneration.errors.generic'));
        } finally {
            setIsLoading(false);
        }
    };

    if (!isOpen) return null;

    const handleClose = () => {
        if (!isLoading) onClose();
    };

    return (
        <Modal
            title={t('contractGeneration.contractModal.title')}
            onClose={handleClose}
            widthClass={stage === 'review' ? 'w-full max-w-5xl' : 'w-full max-w-xl'}
        >
            <div className="space-y-4">
                {apiError && (
                    <div className={`${dangerCard} rounded p-4`} role="alert">
                        <p className="font-semibold">{t('contractGeneration.errors.title')}</p>
                        <p className="mt-1 text-sm">{apiError}</p>
                    </div>
                )}

                {stage === 'generate' && (
                    <>
                        <p className="text-sm text-gray-700">{t('contractGeneration.steps.generateDescription')}</p>
                        <div className="rounded-lg border border-brand/20 bg-blue-50 p-4">
                            <p className="font-semibold">{candidature?.student?.firstName} {candidature?.student?.lastName}</p>
                            <p className="text-sm text-gray-700">{candidature?.jobOffer?.companyName}</p>
                            <p className="text-sm text-gray-700">{candidature?.jobOffer?.title}</p>
                        </div>
                        <div className="flex justify-end gap-3 border-t border-brand/20 pt-4">
                            <button type="button" onClick={handleClose} disabled={isLoading} className={btnOutline}>
                                {t('contractGeneration.contractModal.cancel')}
                            </button>
                            <button type="button" onClick={handleGenerate} disabled={isLoading} className={btnPrimary}>
                                {isLoading ? t('contractGeneration.contractModal.submitting') : t('contractGeneration.contractModal.generate')}
                            </button>
                        </div>
                    </>
                )}

                {stage === 'review' && (
                    <>
                        {generatedContract ? (
                            <div className="rounded-lg border border-green-200 bg-green-50 p-4 text-sm text-green-900" role="status">
                                {t('contractGeneration.steps.reviewDescription')}
                            </div>
                        ) : (
                            <p className="text-sm text-gray-600" role="status">
                                {t('contractGeneration.contractModal.submitting')}
                            </p>
                        )}
                        <div className="flex flex-wrap justify-end gap-3">
                            <button type="button" onClick={handlePreview} disabled={isLoading || !generatedContract} className={btnOutline}>
                                {t('contractGeneration.success.view')}
                            </button>
                            <button type="button" onClick={handleDownload} disabled={isLoading || !generatedContract} className={btnOutline}>
                                {t('contractGeneration.success.download')}
                            </button>
                            {generatedContract && !generatedContract.signedByManager && (
                                <button
                                    type="button"
                                    onClick={() => {
                                        setApiError(null);
                                        setSignatureFile(null);
                                        setStage('sign');
                                    }}
                                    disabled={isLoading}
                                    className={btnPrimary}
                                >
                                    {t('contractGeneration.steps.continueToSign')}
                                </button>
                            )}
                        </div>
                        {isContractPreviewOpen && contractPreviewUrl && (
                            <iframe
                                title={t('contractGeneration.success.previewTitle')}
                                src={contractPreviewUrl}
                                className="h-[65vh] w-full rounded border border-gray-300"
                            />
                        )}
                    </>
                )}

                {stage === 'sign' && (
                    <>
                        <p className="text-sm text-gray-700">{t('contractGeneration.steps.signDescription')}</p>
                        {savedSignature.status === 'loading' && (
                            <p className="text-sm text-gray-600" role="status">{t('contractGeneration.signature.checking')}</p>
                        )}
                        {savedSignature.status === 'error' && (
                            <p className="text-sm text-red-700" role="alert">
                                {t('contractGeneration.errors.signatureLoad')}
                            </p>
                        )}
                        {savedSignature.status === 'existing' && savedSignature.url && (
                            <div className="rounded-lg border border-green-200 bg-green-50 p-4">
                                <p className="mb-2 text-sm font-medium text-green-900">{t('contractGeneration.signature.saved')}</p>
                                <img src={savedSignature.url} alt={t('contractGeneration.signature.preview')} className="h-20 max-w-full object-contain" />
                            </div>
                        )}
                        {savedSignature.status === 'missing' && (
                            <SignaturePad
                                id="manager-signature"
                                label={t('contractGeneration.signature.prompt')}
                                onChange={setSignatureFile}
                            />
                        )}
                        <div className="flex justify-end gap-3 border-t border-brand/20 pt-4">
                            <button type="button" onClick={() => setStage('review')} disabled={isLoading} className={btnOutline}>
                                {t('contractGeneration.steps.backToReview')}
                            </button>
                            <button
                                type="button"
                                onClick={handleSign}
                                disabled={isLoading || savedSignature.status === 'loading' || savedSignature.status === 'error'}
                                className={`${btnPrimary} disabled:opacity-50`}
                            >
                                {isLoading ? t('contractGeneration.steps.signing') : t('contractGeneration.steps.sign')}
                            </button>
                        </div>
                    </>
                )}
            </div>
        </Modal>
    );
};

export default ContractGenerationModal;
