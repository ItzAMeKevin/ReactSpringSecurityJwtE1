import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import DashboardSection from '@/components/layout/DashboardSection.jsx';
import EvaluationMilieuStageForm from '@/dashboards/manager/components/EvaluationMilieuStageForm.jsx';
import InternshipSiteListItem from '@/dashboards/manager/components/InternshipSiteListItem.jsx';
import useHighlightWhenNotified from '@/hooks/useHighlightWhenNotified.js';

const SITE_KIND = 'site';

const EvaluationMilieuStageSection = () => {
    const { t } = useTranslation();
    const { highlightProps } = useHighlightWhenNotified();
    const { milieux } = useOutletContext();
    const [selected, setSelected] = useState(null);

    const handleSuccess = () => {
        milieux.removeById(selected?.id);
        setSelected(null);
    };

    return (
        <>
            <DashboardSection
                title={t('evaluationMilieu.title')}
                status={milieux.status}
                isEmpty={milieux.items.length === 0}
                loadingText={t('evaluationMilieu.loading')}
                errorText={t('evaluationMilieu.error')}
                emptyText={t('evaluationMilieu.empty')}
            >
                {milieux.items.map(item => (
                    <InternshipSiteListItem
                        key={item.id}
                        item={item}
                        onEvaluate={setSelected}
                        {...highlightProps(SITE_KIND, item.id)}
                    />
                ))}
            </DashboardSection>

            <EvaluationMilieuStageForm
                isOpen={selected !== null}
                internship={selected}
                onClose={() => setSelected(null)}
                onSuccess={handleSuccess}
            />
        </>
    );
};

export default EvaluationMilieuStageSection;
