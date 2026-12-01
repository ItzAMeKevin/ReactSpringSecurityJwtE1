import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import DashboardSection from '@/components/layout/DashboardSection.jsx';
import InternEvaluationCard from '@/dashboards/employer/components/InternEvaluationCard.jsx';
import InternEvaluationForm from '@/dashboards/employer/components/InternEvaluationForm.jsx';
import useHighlightWhenNotified from '@/hooks/useHighlightWhenNotified.js';

const EVALUATION_KIND = 'evaluation';

const InternEvaluationSection = () => {
    const { t } = useTranslation();
    const { highlightProps } = useHighlightWhenNotified();
    const { internEvaluations, onInternEvaluated } = useOutletContext();
    const [selected, setSelected] = useState(null);

    const handleSuccess = () => {
        internEvaluations.removeById(selected.id);
        onInternEvaluated();
        setSelected(null);
    };

    return (
        <>
            <DashboardSection
                title={t('internEvaluation.title')}
                status={internEvaluations.status}
                isEmpty={internEvaluations.items.length === 0}
                loadingText={t('internEvaluation.loading')}
                errorText={t('internEvaluation.error')}
                emptyText={t('internEvaluation.empty')}
            >
                {internEvaluations.items.map(item => (
                    <InternEvaluationCard
                        key={item.id}
                        item={item}
                        onEvaluate={setSelected}
                        {...highlightProps(EVALUATION_KIND, item.id)}
                    />
                ))}
            </DashboardSection>

            {selected && (
                <InternEvaluationForm
                    internship={selected}
                    onClose={() => setSelected(null)}
                    onSuccess={handleSuccess}
                />
            )}
        </>
    );
};

export default InternEvaluationSection;
