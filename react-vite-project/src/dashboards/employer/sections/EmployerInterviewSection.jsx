import { useEffect } from "react";
import { useOutletContext } from "react-router-dom";
import { useTranslation } from "react-i18next";
import DashboardSection from "@/components/layout/DashboardSection.jsx";
import InterviewCard from "@/dashboards/employer/components/InterviewCard.jsx";
import useHighlightWhenNotified from "@/hooks/useHighlightWhenNotified.js";

const EmployerInterviewSection = () => {
    const { t } = useTranslation();
    const { interviews, offers, hireInOffer } = useOutletContext();
    const { highlightProps } = useHighlightWhenNotified();

    useEffect(() => {
        void interviews.refresh();
    }, [interviews.refresh]);

    const handleDecided = (interviewId, kind, nextStatus) => {
        interviews.updateById(interviewId, { applicationStatus: nextStatus });
        void offers.refresh();
        if (kind === "hire") hireInOffer();
    };

    return (
        <DashboardSection
            title={t("personalSpaceEmployer.nav.interviews")}
            status={interviews.status}
            isEmpty={interviews.items.length === 0}
            loadingText={t("employerInterviews.loading")}
            errorText={t("errors.generic")}
            emptyText={t("employerInterviews.empty")}
        >
            {interviews.items.map((interview) => (
                <InterviewCard
                    key={interview.id}
                    interview={interview}
                    onDecided={handleDecided}
                    {...highlightProps("interview", interview.id)}
                />
            ))}
        </DashboardSection>
    );
};

export default EmployerInterviewSection;
