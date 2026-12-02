import { useState } from 'react';
import { useTranslation } from 'react-i18next';
import LikertRow from '@/components/ui/LikertRow.jsx';
import Modal from '@/components/ui/Modal.jsx';
import { INTERN_EVALUATION_SECTIONS, INTERN_EVALUATION_SCALE } from '@/config/internEvaluationCriteria.js';
import fetcher from '@/utils/fetcher.js';
import DevFillButtons from '@/dev/DevFillButtons.jsx';
import { internEvaluationValues } from '@/dev/devData.js';
import { getApiErrorKey } from '@/utils/apiError.js';
import { btnPrimary, btnOutline, inputField, textError, sectionTitle } from '@/styles/classes.js';

const ALL_CRITERIA = INTERN_EVALUATION_SECTIONS.flatMap(({ key, criteria }) => criteria.map(c => `${key}.${c}`));
const APPRAISALS = ['exceeds', 'meets', 'partial', 'insufficient'];
const YES_NO_OPTIONS = ['oui', 'non'];
const WELCOME_OPTIONS = ['oui', 'non', 'peutEtre'];

const getInitialState = () => ({
    ratings: {},
    globalAppraisal: '',
    appraisalDetails: '',
    discussedWithIntern: '',
    supervisionHoursPerWeek: '',
    welcomeAgain: '',
    comments: '',
    evaluatorName: '',
    evaluatorRole: '',
    signature: '',
    signatureDate: new Date().toISOString().split('T')[0],
});

const toPayload = (form) => ({
    ...form,
    discussedWithIntern: form.discussedWithIntern === '' ? null : form.discussedWithIntern === 'oui',
    supervisionHoursPerWeek: form.supervisionHoursPerWeek === '' ? null : Number(form.supervisionHoursPerWeek),
});

const RadioGroup = ({ name, options, value, onChange, label }) => (
    <div className="flex flex-wrap gap-4">
        {options.map(opt => (
            <label key={opt} className="flex cursor-pointer items-center gap-2 text-sm text-main">
                <input
                    type="radio"
                    name={name}
                    checked={value === opt}
                    onChange={() => onChange(opt)}
                    className="accent-brand"
                />
                {label(opt)}
            </label>
        ))}
    </div>
);

const InternEvaluationForm = ({ internship, onClose, onSuccess }) => {
    const { t } = useTranslation();
    const [form, setForm] = useState(getInitialState);
    const [submitting, setSubmitting] = useState(false);
    const [error, setError] = useState(null);

    const setField = (key, value) => setForm(prev => ({ ...prev, [key]: value }));
    const setRating = (key, value) =>
        setForm(prev => ({ ...prev, ratings: { ...prev.ratings, [key]: value } }));

    const isFormValid = () =>
        ALL_CRITERIA.every(c => form.ratings[c]) &&
        form.globalAppraisal && form.evaluatorName.trim() && form.signature.trim();

    const handleClose = () => {
        if (!submitting) onClose();
    };

    const handleSubmit = async () => {
        setError(null);
        if (!isFormValid()) {
            setError(t('internEvaluation.form.errors.incomplete'));
            return;
        }
        setSubmitting(true);
        try {
            const res = await fetcher(`/employer/interns/${internship?.id}/evaluation`, {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify(toPayload(form)),
            });
            if (!res.ok) throw new Error(await getApiErrorKey(res));
            onSuccess();
        } catch (err) {
            setError(t(err.message?.startsWith('errors.') ? err.message : 'internEvaluation.form.errors.generic'));
        } finally {
            setSubmitting(false);
        }
    };

    const internName = `${internship.studentFirstName} ${internship.studentLastName}`;

    return (
        <Modal
            title={t('internEvaluation.form.title', { name: internName })}
            onClose={handleClose}
            widthClass="w-full max-w-4xl"
        >
            <div className="space-y-8">
                <DevFillButtons
                    cases={[
                        { label: 'Remplir (complet)', run: () => setForm(prev => ({ ...prev, ...internEvaluationValues(true) })) },
                        { label: 'Incomplet', run: () => setForm({ ...getInitialState(), ...internEvaluationValues(false) }) },
                    ]}
                />
                <section className="rounded border border-brand/20 bg-brand/5 p-4" aria-label={t('internEvaluation.form.legend.title')}>
                    <h3 className="mb-2 text-sm font-bold text-main">{t('internEvaluation.form.legend.title')}</h3>
                    <ul className="grid gap-1 text-sm text-main sm:grid-cols-2">
                        {INTERN_EVALUATION_SCALE.map(opt => (
                            <li key={opt}>
                                <span className="font-semibold">{t(`internEvaluation.form.scale.${opt}`)}</span>
                                {' = '}
                                {t(`internEvaluation.form.legend.${opt}`)}
                            </li>
                        ))}
                    </ul>
                </section>


                {INTERN_EVALUATION_SECTIONS.map(({ key, criteria }) => (
                    <fieldset key={key}>
                        <legend className={sectionTitle}>{t(`internEvaluation.form.sections.${key}`)}</legend>
                        {criteria.map(c => (
                            <LikertRow
                                key={c}
                                name={`${key}.${c}`}
                                label={t(`internEvaluation.form.criteria.${key}.${c}`)}
                                value={form.ratings[`${key}.${c}`]}
                                onChange={setRating}
                                optionLabel={opt => t(`internEvaluation.form.scale.${opt}`)}
                            />
                        ))}
                    </fieldset>
                ))}

                <fieldset className="space-y-3">
                    <legend className={sectionTitle}>{t('internEvaluation.form.global.section')}</legend>
                    <RadioGroup
                        name="globalAppraisal"
                        options={APPRAISALS}
                        value={form.globalAppraisal}
                        onChange={v => setField('globalAppraisal', v)}
                        label={opt => t(`internEvaluation.form.global.appraisals.${opt}`)}
                    />
                    <label className="block text-sm font-semibold text-main">
                        {t('internEvaluation.form.global.details')}
                        <textarea
                            value={form.appraisalDetails}
                            onChange={e => setField('appraisalDetails', e.target.value)}
                            rows={3}
                            className={`${inputField} mt-1`}
                        />
                    </label>
                    <p className="text-sm font-semibold text-main">{t('internEvaluation.form.global.discussed')}</p>
                    <RadioGroup
                        name="discussedWithIntern"
                        options={YES_NO_OPTIONS}
                        value={form.discussedWithIntern}
                        onChange={v => setField('discussedWithIntern', v)}
                        label={opt => t(`internEvaluation.form.${opt}`)}
                    />
                    <label className="block text-sm font-semibold text-main">
                        {t('internEvaluation.form.global.supervisionHours')}
                        <input
                            type="number"
                            min="0"
                            value={form.supervisionHoursPerWeek}
                            onChange={e => setField('supervisionHoursPerWeek', e.target.value)}
                            className={`${inputField} mt-1 w-32`}
                        />
                    </label>
                    <p className="text-sm font-semibold text-main">{t('internEvaluation.form.global.welcomeAgain')}</p>
                    <RadioGroup
                        name="welcomeAgain"
                        options={WELCOME_OPTIONS}
                        value={form.welcomeAgain}
                        onChange={v => setField('welcomeAgain', v)}
                        label={opt => t(`internEvaluation.form.welcome.${opt}`)}
                    />
                    <label className="block text-sm font-semibold text-main">
                        {t('internEvaluation.form.comments')}
                        <textarea
                            value={form.comments}
                            onChange={e => setField('comments', e.target.value)}
                            rows={4}
                            placeholder={t('internEvaluation.form.commentsPlaceholder')}
                            className={`${inputField} mt-1`}
                        />
                    </label>
                </fieldset>

                <fieldset>
                    <legend className={sectionTitle}>{t('internEvaluation.form.signature.section')}</legend>
                    <div className="grid grid-cols-2 gap-4">
                        {[
                            ['evaluatorName', 'name', 'text'],
                            ['evaluatorRole', 'role', 'text'],
                            ['signature', 'label', 'text'],
                            ['signatureDate', 'date', 'date'],
                        ].map(([field, labelKey, type]) => (
                            <div key={field}>
                                <label className="mb-1 block text-sm font-semibold text-main">
                                    {t(`internEvaluation.form.signature.${labelKey}`)}
                                </label>
                                <input
                                    type={type}
                                    value={form[field]}
                                    onChange={e => setField(field, e.target.value)}
                                    className={inputField}
                                />
                            </div>
                        ))}
                    </div>
                </fieldset>

                {error && (
                    <p className={`${textError} rounded border border-red-200 bg-red-50 p-3 text-sm`} role="alert">
                        {error}
                    </p>
                )}

                <div className="flex items-center justify-end gap-3 border-t border-brand/20 pt-4">
                    <button
                        type="button"
                        onClick={handleClose}
                        disabled={submitting}
                        className={`${btnOutline} disabled:opacity-50`}
                    >
                        {t('internEvaluation.form.cancel')}
                    </button>
                    <button
                        type="button"
                        onClick={handleSubmit}
                        disabled={submitting}
                        className={`${btnPrimary} disabled:opacity-50`}
                    >
                        {submitting ? t('internEvaluation.form.submitting') : t('internEvaluation.form.submit')}
                    </button>
                </div>
            </div>
        </Modal>
    );
};

export default InternEvaluationForm;
