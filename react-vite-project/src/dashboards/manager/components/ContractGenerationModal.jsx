import { useEffect, useState } from 'react';
import { useTranslation } from 'react-i18next';
import fetcher from '@/utils/fetcher.js';
import { getApiErrorKey } from '@/utils/apiError.js';
import Modal from '@/components/ui/Modal.jsx';
import SignaturePad from '@/components/ui/SignaturePad.jsx';
import { btnOutline, btnPrimary, dangerCard } from '@/styles/classes.js';

const pdfBlob = (contract) => {
    const bytes = Uint8Array.from(atob(contract.content), (character) => character.charCodeAt(0));
    return new Blob([bytes], { type: contract.contentType || 'application/pdf' });
};

const ContractGenerationModal = ({ isOpen, onClose, candidature, hasExistingContract, onSuccess }) => {
    const { t } = useTranslation();
    const [stage, setStage] = useState('generate');
    const [isLoading, setIsLoading] = useState(false);
    const [apiError, setApiError] = useState(null);
    const [signatureState, setSignatureState] = useState('loading');
    const [signaturePreview, setSignaturePreview] = useState(null);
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
        let signatureUrl = null;
        setStage(hasExistingContract ? 'review' : 'generate');
        setIsLoading(false);
        setApiError(null);
        setSignatureState('loading');
        setSignaturePreview(null);
        setSignatureFile(null);
        setGeneratedContract(null);
        setContractPreviewUrl(null);
        setIsContractPreviewOpen(false);

        const loadSignature = async () => {
            try {
                const response = await fetcher('/notifications/signature');
                if (response.status === 404) {
                    if (isActive) setSignatureState('missing');
                    return;
                }
                if (!response.ok) {
                    throw new Error(t('contractGeneration.errors.signatureLoad'));
                }

                signatureUrl = URL.createObjectURL(await response.blob());
                if (isActive) {
                    setSignaturePreview(signatureUrl);
                    setSignatureState('existing');
                }
            } catch (error) {
                if (isActive) {
                    setSignatureState('error');
                }
            }
        };

        void loadSignature();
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
            if (signatureUrl) URL.revokeObjectURL(signatureUrl);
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
            onSuccess?.();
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
        let downloadUrl = null;
        try {
            const latestContract = await fetchLatestContract();
            if (!latestContract) return;
            downloadUrl = URL.createObjectURL(pdfBlob(latestContract));
            const downloadLink = document.createElement('a');
            downloadLink.href = downloadUrl;
            downloadLink.download = latestContract.fileName || 'contrat-de-stage.pdf';
            document.body.appendChild(downloadLink);
            downloadLink.click();
            downloadLink.remove();
        } catch (error) {
            setApiError(error.message || t('contractGeneration.errors.generic'));
        } finally {
            if (downloadUrl) window.setTimeout(() => URL.revokeObjectURL(downloadUrl), 1000);
            setIsLoading(false);
        }
    };

    const handleSign = async () => {
        setApiError(null);
        setIsLoading(true);
        try {
            if (signatureState === 'error' || signatureState === 'loading') {
                throw new Error(t('contractGeneration.errors.signatureLoad'));
            }

            if (signatureState === 'missing') {
                if (!signatureFile) {
                    throw new Error(t('contractGeneration.errors.signatureRequired'));
                }
                const formData = new FormData();
                formData.append('file', signatureFile);
                const signatureResponse = await fetcher('/notifications/signature', {
                    method: 'POST',
                    body: formData,
                });
                if (!signatureResponse.ok) {
                    throw new Error(t('contractGeneration.errors.signatureSave'));
                }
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
            setSignatureState('existing');
            setSignatureFile(null);
            setContractPreviewUrl(URL.createObjectURL(pdfBlob(signedContract)));
            setIsContractPreviewOpen(true);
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
                        <div className="flex justify-end border-t border-brand/20 pt-4">
                            <button type="button" onClick={handleClose} disabled={isLoading} className={btnOutline}>
                                {t('contractGeneration.contractModal.cancel')}
                            </button>
                        </div>
                    </>
                )}

                {stage === 'sign' && (
                    <>
                        <p className="text-sm text-gray-700">{t('contractGeneration.steps.signDescription')}</p>
                        {signatureState === 'loading' && (
                            <p className="text-sm text-gray-600" role="status">{t('contractGeneration.signature.checking')}</p>
                        )}
                        {signatureState === 'error' && (
                            <p className="text-sm text-red-700" role="alert">
                                {t('contractGeneration.errors.signatureLoad')}
                            </p>
                        )}
                        {signatureState === 'existing' && signaturePreview && (
                            <div className="rounded-lg border border-green-200 bg-green-50 p-4">
                                <p className="mb-2 text-sm font-medium text-green-900">{t('contractGeneration.signature.saved')}</p>
                                <img src={signaturePreview} alt={t('contractGeneration.signature.preview')} className="h-20 max-w-full object-contain" />
                            </div>
                        )}
                        {signatureState === 'missing' && (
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
                                disabled={isLoading || signatureState === 'loading' || signatureState === 'error'}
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
