import { useTranslation } from 'react-i18next';
import scrollIntoViewOnMount from '@/utils/scrollIntoViewOnMount.js';
import { cardItem, cardHighlighted, btnSmPrimary, textMuted } from '@/styles/classes.js';

const InternEvaluationListItem = ({ item, isHighlighted, onClearHighlight, onView }) => {
    const { t, i18n } = useTranslation();

    const handleView = () => {
        onClearHighlight();
        onView(item);
    };

    return (
        <div
            ref={isHighlighted ? scrollIntoViewOnMount : undefined}
            onClick={isHighlighted ? onClearHighlight : undefined}
            className={`${cardItem} flex items-center justify-between gap-4 ${isHighlighted ? cardHighlighted : ''}`}
        >
            <div className="min-w-0 flex-1">
                <p className="font-semibold text-main">{item.studentFirstName} {item.studentLastName}</p>
                <p className={`${textMuted} text-sm`}>{item.companyName} — {item.jobTitle}</p>
                <p className={`${textMuted} text-xs`}>
                    {t('managerInternEvaluation.submittedOn', {
                        date: new Date(item.submittedAt).toLocaleDateString(i18n.language),
                    })}
                </p>
            </div>
            <button type="button" onClick={handleView} className={btnSmPrimary}>
                {t('managerInternEvaluation.view')}
            </button>
        </div>
    );
};

export default InternEvaluationListItem;
