import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { useTranslation } from "react-i18next";
import useFetchList from "@/hooks/useFetchList.js";
import useToast from "@/hooks/useToast.js";
import DashboardLayout from "@/components/layout/DashboardLayout.jsx";
import Modal from "@/components/ui/Modal.jsx";
import ToastPopup from "@/components/ui/ToastPopup.jsx";
import FormJobOffer from "@/dashboards/employer/components/FormJobOffer.jsx";
import { EMPLOYER_OFFER_SECTIONS } from "@/dashboards/employer/employerOfferSections.js";
import useSharedNotifications from "@/hooks/useSharedNotifications.js";
import getLocalizedNotification from "@/utils/getLocalizedNotification.js";
import { btnPrimary, btnOutline, btnModalPrimary, textMuted, dangerCard } from "@/styles/classes.js";

const PersonalSpaceEmployer = () => {
    const { t } = useTranslation();
    const navigate = useNavigate();
    const offers = useFetchList("/employer");
    const interviews = useFetchList("/employer/interviews");
    const hirePending = useFetchList("/employer/candidates/hire-pending");
    const contracts = useFetchList("/notifications/contract");
    const internEvaluations = useFetchList("/employer/interns/evaluation");
    const [form, setForm] = useState(null);
    const [showCloseConfirm, setShowCloseConfirm] = useState(false);
    const { message, showMessage, clearMessage } = useToast();
    const { notifications } = useSharedNotifications();
    const evalAlerts = notifications.filter((notification) => notification.event === "EVAL_REQUIRED");

    const openForm = (offer = null) => {
        setForm({ offer });
        setShowCloseConfirm(false);
    };

    const closeForm = () => {
        setForm(null);
        setShowCloseConfirm(false);
    };

    const handleFormSuccess = () => {
        showMessage(form.offer ? "personalSpaceEmployer.offerUpdated" : "personalSpaceEmployer.offerCreated");
        closeForm();
        void offers.reload();
        navigate("offres/en-attente");
    };

    const hireInOffer = () => {
        showMessage("personalSpaceEmployer.hireOfferSent");
        void hirePending.reload();
    };

    const handleContractSigned = (contract) => {
        contracts.updateById(contract.id, contract);
        showMessage("contrats.signSuccess");
    };

    const countOffers = (status) =>
        offers.status === "loaded" ? offers.items.filter((offer) => offer.status === status).length : null;

    const items = [
        ...EMPLOYER_OFFER_SECTIONS.map(({ path, labelKey, countedStatus }) => ({
            to: path,
            label: t(labelKey),
            count: countOffers(countedStatus),
        })),
        { to: "entrevues", label: t("personalSpaceEmployer.nav.interviews"), count: interviews.count },
        { to: "embauches-en-attente", label: t("personalSpaceEmployer.nav.hirePending"), count: hirePending.count },
        { to: "contrats", label: t("personalSpaceEmployer.nav.contracts"), count: contracts.count },
        { to: "evaluations", label: t("personalSpaceEmployer.nav.internEvaluations"), count: internEvaluations.count },
        { to: "signature", label: t("maSignature.nav"), count: null },
    ];

    const actions = (
        <button type="button" onClick={() => openForm()} className={`${btnPrimary} w-full`}>
            {t("personalSpaceEmployer.createJobOffer")}
        </button>
    );

    return (
        <>
            {message && <ToastPopup message={t(message.key, message.params)} variant={message.variant} onClose={clearMessage} />}
            {evalAlerts.length > 0 && (
                <div className={`${dangerCard} mx-4 mt-4 rounded-lg p-4`} role="alert">
                    <p className="font-semibold">{t("notifications.types.EVAL_REQUIRED.title")}</p>
                    <ul className="mt-2 space-y-1 text-sm">
                        {evalAlerts.map((notification) => (
                            <li key={notification.id}>{getLocalizedNotification(notification, t).message}</li>
                        ))}
                    </ul>
                </div>
            )}
            <DashboardLayout
                title={t("personalSpaceEmployer.title")}
                items={items}
                actions={actions}
                context={{
                    offers, interviews, hirePending, contracts, internEvaluations, openForm, hireInOffer,
                    onInternEvaluated: () => showMessage("internEvaluation.success"),
                    onInterviewScheduled: interviews.reload,
                    onContractSigned: handleContractSigned,
                }}
            />
            {form && (
                <Modal
                    title={t(form.offer ? "personalSpaceEmployer.editJobOffer" : "personalSpaceEmployer.createJobOffer")}
                    onClose={() => setShowCloseConfirm(true)}
                    widthClass="w-full max-w-2xl"
                >
                    <FormJobOffer offer={form.offer} onSuccess={handleFormSuccess} onCancel={() => setShowCloseConfirm(true)} />
                </Modal>
            )}
            {showCloseConfirm && (
                <div className="fixed inset-0 z-[1001] flex items-center justify-center bg-black/40">
                    <div className="mx-4 w-full max-w-sm rounded-lg bg-white p-6 shadow-xl">
                        <h3 className="mb-2 text-lg font-bold text-main">{t("personalSpaceEmployer.confirmClose.title")}</h3>
                        <p className={`mb-6 text-sm ${textMuted}`}>{t("personalSpaceEmployer.confirmClose.message")}</p>
                        <div className="flex justify-end gap-2">
                            <button type="button" onClick={() => setShowCloseConfirm(false)} className={`${btnOutline} text-sm`}>
                                {t("personalSpaceEmployer.confirmClose.cancel")}
                            </button>
                            <button type="button" onClick={closeForm} className={btnModalPrimary}>
                                {t("personalSpaceEmployer.confirmClose.confirm")}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </>
    );
};

export default PersonalSpaceEmployer;
