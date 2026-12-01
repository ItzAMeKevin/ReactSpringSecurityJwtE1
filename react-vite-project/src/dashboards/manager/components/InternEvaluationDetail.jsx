import { useTranslation } from 'react-i18next';
import Modal from '@/components/ui/Modal.jsx';
import { INTERN_EVALUATION_SECTIONS } from '@/config/internEvaluationCriteria.js';
import { sectionTitle, textMuted } from '@/styles/classes.js';

const Detail = ({ label, value }) => (
    value === null || value === undefined || value === '' ? null : (
        <p className="text-sm text-main">
            <span className="font-semibold">{label} : </span>
            {value}
        </p>
    )
);

const InternEvaluationDetail = ({ evaluation, onClose }) => {
    const { t } = useTranslation();
    const form = (key, params) => t(`internEvaluation.form.${key}`, params);
    const yesNo = (value) => (value === null || value === undefined ? null : form(value ? 'oui' : 'non'));

    return (
        <Modal
            title={form('title', { name: `${evaluation.studentFirstName} ${evaluation.studentLastName}` })}
            onClose={onClose}
            widthClass="w-full max-w-4xl"
        >
            <div className="space-y-6">
                <p className={`${textMuted} text-sm`}>{evaluation.companyName} — {evaluation.jobTitle}</p>

                {INTERN_EVALUATION_SECTIONS.map(({ key, criteria }) => (
                    <section key={key}>
                        <h3 className={sectionTitle}>{form(`sections.${key}`)}</h3>
                        <ul className="divide-y divide-brand/10">
                            {criteria.map(criterion => {
                                const rating = evaluation.ratings[`${key}.${criterion}`];
                                return (
                                    <li key={criterion} className="flex items-start justify-between gap-4 py-2 text-sm text-main">
                                        <span>{form(`criteria.${key}.${criterion}`)}</span>
                                        <span className="shrink-0 font-semibold">{rating ? form(`legend.${rating}`) : '—'}</span>
                                    </li>
                                );
                            })}
                        </ul>
                    </section>
                ))}

                <section className="space-y-2">
                    <h3 className={sectionTitle}>{form('global.section')}</h3>
                    <p className="text-sm font-semibold text-main">
                        {evaluation.globalAppraisal && form(`global.appraisals.${evaluation.globalAppraisal}`)}
                    </p>
                    <Detail label={form('global.details')} value={evaluation.appraisalDetails} />
                    <Detail label={form('global.discussed')} value={yesNo(evaluation.discussedWithIntern)} />
                    <Detail label={form('global.supervisionHours')} value={evaluation.supervisionHoursPerWeek} />
                    <Detail
                        label={form('global.welcomeAgain')}
                        value={evaluation.welcomeAgain && form(`welcome.${evaluation.welcomeAgain}`)}
                    />
                    <Detail label={form('comments')} value={evaluation.comments} />
                </section>

                <section className="space-y-2">
                    <h3 className={sectionTitle}>{form('signature.section')}</h3>
                    <Detail label={form('signature.name')} value={evaluation.evaluatorName} />
                    <Detail label={form('signature.role')} value={evaluation.evaluatorRole} />
                    <Detail label={form('signature.label')} value={evaluation.signature} />
                    <Detail label={form('signature.date')} value={evaluation.signatureDate} />
                </section>
            </div>
        </Modal>
    );
};

export default InternEvaluationDetail;
