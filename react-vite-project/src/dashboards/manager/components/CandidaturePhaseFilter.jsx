import { useTranslation } from "react-i18next";
import FilterCards from "@/components/ui/FilterCards.jsx";
import { CANDIDATURE_PHASES, DECLINED_FILTER } from "@/dashboards/manager/candidaturePhases.js";

const declinedChipClass = (isActive) =>
    `self-end rounded-full border px-3 py-1 text-sm font-medium transition-colors ${
        isActive ? "border-red-400 bg-red-100 text-red-800" : "border-brand/20 text-main/70 hover:bg-red-50"
    }`;

const CandidaturePhaseFilter = ({ counts, value, onChange }) => {
    const { t } = useTranslation();
    const options = CANDIDATURE_PHASES.map(({ key }, index) => ({
        key,
        label: `${index + 1}. ${t(`candidatureTracking.phases.${key}`)}`,
        count: counts[key],
    }));

    return (
        <div className="flex flex-col gap-2">
            <FilterCards
                options={options}
                value={value}
                onChange={onChange}
                ariaLabel={t("candidatureTracking.phases.filterLabel")}
                columnsClass="md:grid-cols-3 lg:grid-cols-6"
            />
            <button
                type="button"
                aria-pressed={value === DECLINED_FILTER}
                onClick={() => onChange(value === DECLINED_FILTER ? null : DECLINED_FILTER)}
                className={declinedChipClass(value === DECLINED_FILTER)}
            >
                {t("candidatureTracking.phases.declined", { count: counts[DECLINED_FILTER] })}
            </button>
        </div>
    );
};

export default CandidaturePhaseFilter;
