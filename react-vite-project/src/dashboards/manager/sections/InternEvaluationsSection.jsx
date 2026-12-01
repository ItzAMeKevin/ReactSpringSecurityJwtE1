import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import DashboardSection from '@/components/layout/DashboardSection.jsx';
import InternEvaluationDetail from '@/dashboards/manager/components/InternEvaluationDetail.jsx';
import InternEvaluationListItem from '@/dashboards/manager/components/InternEvaluationListItem.jsx';
import useHighlightWhenNotified from '@/hooks/useHighlightWhenNotified.js';

const EVALUATION_KIND = 'evaluation';

const InternEvaluationsSection = () => {
    const { t } = useTranslation();
    const { highlightProps } = useHighlightWhenNotified();
    const { internEvaluations } = useOutletContext();
    const [selected, setSelected] = useState(null);

    return (
        <>
            <DashboardSection
                title={t('managerInternEvaluation.title')}
                status={internEvaluations.status}
                isEmpty={internEvaluations.items.length === 0}
                loadingText={t('managerInternEvaluation.loading')}
                errorText={t('managerInternEvaluation.error')}
                emptyText={t('managerInternEvaluation.empty')}
            >
                {internEvaluations.items.map(item => (
                    <InternEvaluationListItem
                        key={item.id}
                        item={item}
                        onView={setSelected}
                        {...highlightProps(EVALUATION_KIND, item.id)}
                    />
                ))}
            </DashboardSection>

            {selected && <InternEvaluationDetail evaluation={selected} onClose={() => setSelected(null)} />}
        </>
    );
};

export default InternEvaluationsSection;
