import { useTranslation } from 'react-i18next';
import scrollIntoViewOnMount from '@/utils/scrollIntoViewOnMount.js';
import { cardItem, cardHighlighted, btnSmPrimary, textMuted } from '@/styles/classes.js';
import { formatDateFrench } from '@/utils/dateFormatting.js';

const InternshipSiteListItem = ({ item, isHighlighted, onClearHighlight, onEvaluate }) => {
    const { t } = useTranslation();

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
                <p className={`${textMuted} text-sm`}>{item.companyName}</p>
                <p className={`${textMuted} text-xs`}>{formatDateFrench(item.startDate)}</p>
            </div>
            <button type="button" onClick={handleEvaluate} className={btnSmPrimary}>
                {t('evaluationMilieu.evaluer')}
            </button>
        </div>
    );
};

export default InternshipSiteListItem;
