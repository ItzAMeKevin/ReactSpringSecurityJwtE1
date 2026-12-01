import { useTranslation } from 'react-i18next';
import scrollIntoViewOnMount from '@/utils/scrollIntoViewOnMount.js';
import { formatSlotDate } from '@/utils/dateFormatting.js';
import { cardItem, cardHighlighted, btnSmPrimary, textMuted } from '@/styles/classes.js';

const InternEvaluationCard = ({ item, isHighlighted, onClearHighlight, onEvaluate }) => {
    const { t, i18n } = useTranslation();

    const handleEvaluate = () => {
        onClearHighlight();
        onEvaluate(item);
    };

    return (
        <div
            ref={isHighlighted ? scrollIntoViewOnMount : undefined}
            onClick={isHighlighted ? onClearHighlight : undefined}
            className={`${cardItem} flex items-center justify-between gap-4 ${isHighlighted ? cardHighlighted : ''}`}
        >
            <div className="min-w-0 flex-1">
                <p className="font-semibold text-main">{item.studentFirstName} {item.studentLastName}</p>
                <p className={`${textMuted} text-sm`}>{item.jobTitle}</p>
                <p className={`${textMuted} text-xs`}>
                    {t('internEvaluation.period', {
                        start: formatSlotDate(item.startDate, i18n.language),
                        end: formatSlotDate(item.endDate, i18n.language),
                    })}
                </p>
            </div>
            <button type="button" onClick={handleEvaluate} className={btnSmPrimary}>
                {t('internEvaluation.evaluate')}
            </button>
        </div>
    );
};

export default InternEvaluationCard;
