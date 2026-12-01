import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import DashboardSection from '@/components/layout/DashboardSection.jsx';
import InternEvaluationForm from '@/dashboards/employer/components/InternEvaluationForm.jsx';
import useHighlightWhenNotified from '@/hooks/useHighlightWhenNotified.js';
import { cardItem, cardHighlighted, btnSmPrimary, textMuted } from '@/styles/classes.js';
import { formatSlotDate } from '@/utils/dateFormatting.js';

const EVALUATION_KIND = 'evaluation';

const InternEvaluationSection = () => {
    const { t, i18n } = useTranslation();
    const { isHighlighted } = useHighlightWhenNotified();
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
                    <div
                        key={item.id}
                        className={`${cardItem} flex items-center justify-between gap-4 ${isHighlighted(EVALUATION_KIND, item.id) ? cardHighlighted : ''}`}
                    >
                        <div className="min-w-0 flex-1">
                            <p className="font-semibold text-main">
                                {item.studentFirstName} {item.studentLastName}
                            </p>
                            <p className={`${textMuted} text-sm`}>{item.jobTitle}</p>
                            <p className={`${textMuted} text-xs`}>
                                {t('internEvaluation.period', {
                                    start: formatSlotDate(item.startDate, i18n.language),
                                    end: formatSlotDate(item.endDate, i18n.language),
                                })}
                            </p>
                        </div>
                        <button type="button" onClick={() => setSelected(item)} className={btnSmPrimary}>
                            {t('internEvaluation.evaluate')}
                        </button>
                    </div>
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
