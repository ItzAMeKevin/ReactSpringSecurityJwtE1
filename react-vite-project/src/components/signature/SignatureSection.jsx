import { useState } from "react";
import { useTranslation } from "react-i18next";
import DashboardSection from "@/components/layout/DashboardSection.jsx";
import SignaturePad from "@/components/ui/SignaturePad.jsx";
import useSavedSignature from "@/hooks/useSavedSignature.js";
import { btnOutline, btnPrimary, dangerCard, successCard, textMuted } from "@/styles/classes.js";

const SECTION_STATUS = { loading: "loading", error: "error" };

const SignatureSection = () => {
    const { t } = useTranslation();
    const signature = useSavedSignature();
    const [isEditing, setIsEditing] = useState(false);
    const [file, setFile] = useState(null);
    const [isSaving, setIsSaving] = useState(false);
    const [feedback, setFeedback] = useState(null);

    const hasSignature = signature.status === "existing";

    const startEditing = () => {
        setFile(null);
        setFeedback(null);
        setIsEditing(true);
    };

    const handleSave = async () => {
        if (!file) {
            setFeedback({ card: dangerCard, key: "maSignature.errors.required" });
            return;
        }
        setIsSaving(true);
        try {
            await signature.save(file);
            setIsEditing(false);
            setFeedback({ card: successCard, key: "maSignature.saved" });
        } catch (error) {
            setFeedback({ card: dangerCard, key: error.message });
        } finally {
            setIsSaving(false);
        }
    };

    return (
        <DashboardSection
            title={t("maSignature.title")}
            status={SECTION_STATUS[signature.status] ?? "loaded"}
            isEmpty={false}
            loadingText={t("maSignature.loading")}
            errorText={t("maSignature.errors.load")}
        >
            <p className={textMuted}>{t("maSignature.description")}</p>
            {feedback && (
                <div className={`${feedback.card} rounded p-3`} role={feedback.card === dangerCard ? "alert" : "status"}>
                    {t(feedback.key)}
                </div>
            )}
            {isEditing ? (
                <>
                    <SignaturePad id="saved-signature" label={t("maSignature.prompt")} onChange={setFile} />
                    <div className="flex justify-end gap-3">
                        <button type="button" className={btnOutline} onClick={() => setIsEditing(false)} disabled={isSaving}>
                            {t("maSignature.cancel")}
                        </button>
                        <button type="button" className={btnPrimary} onClick={handleSave} disabled={isSaving}>
                            {isSaving ? t("maSignature.saving") : t("maSignature.save")}
                        </button>
                    </div>
                </>
            ) : (
                <>
                    {hasSignature && signature.url ? (
                        <img
                            src={signature.url}
                            alt={t("maSignature.previewAlt")}
                            className="h-28 max-w-full self-start rounded border border-gray-200 bg-white object-contain p-2"
                        />
                    ) : (
                        <p className={textMuted}>{t("maSignature.none")}</p>
                    )}
                    <button type="button" className={`${btnPrimary} self-start`} onClick={startEditing}>
                        {t(hasSignature ? "maSignature.edit" : "maSignature.create")}
                    </button>
                </>
            )}
        </DashboardSection>
    );
};

export default SignatureSection;
