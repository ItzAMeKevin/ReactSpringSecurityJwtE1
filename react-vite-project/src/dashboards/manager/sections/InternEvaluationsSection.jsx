import { useState } from 'react';
import { useOutletContext } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import DashboardSection from '@/components/layout/DashboardSection.jsx';
import InternEvaluationDetail from '@/dashboards/manager/components/InternEvaluationDetail.jsx';
import { cardItem, btnSmPrimary, textMuted } from '@/styles/classes.js';

const InternEvaluationsSection = () => {
    const { t, i18n } = useTranslation();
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
                    <div key={item.id} className={`${cardItem} flex items-center justify-between gap-4`}>
                        <div className="min-w-0 flex-1">
                            <p className="font-semibold text-main">{item.studentFirstName} {item.studentLastName}</p>
                            <p className={`${textMuted} text-sm`}>{item.companyName} — {item.jobTitle}</p>
                            <p className={`${textMuted} text-xs`}>
                                {t('managerInternEvaluation.submittedOn', {
                                    date: new Date(item.submittedAt).toLocaleDateString(i18n.language),
                                })}
                            </p>
                        </div>
                        <button type="button" onClick={() => setSelected(item)} className={btnSmPrimary}>
                            {t('managerInternEvaluation.view')}
                        </button>
                    </div>
                ))}
            </DashboardSection>

            {selected && <InternEvaluationDetail evaluation={selected} onClose={() => setSelected(null)} />}
        </>
    );
};

export default InternEvaluationsSection;
