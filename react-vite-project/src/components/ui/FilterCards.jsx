const cardClass = (isActive) =>
    `flex flex-col items-start gap-1 rounded-xl border px-4 py-3 text-left transition-colors ${
        isActive ? "border-brand bg-brand/10 ring-2 ring-brand" : "border-brand/20 bg-white/40 hover:bg-brand/5"
    }`;

const FilterCards = ({ options, value, onChange, ariaLabel, columnsClass = "md:grid-cols-4" }) => (
    <div className={`grid grid-cols-2 gap-3 ${columnsClass}`} role="group" aria-label={ariaLabel}>
        {options.map(({ key, label, count }) => (
            <button
                key={key}
                type="button"
                aria-pressed={value === key}
                onClick={() => onChange(value === key ? null : key)}
                className={cardClass(value === key)}
            >
                <span className="text-xs font-semibold uppercase tracking-wide text-main/60">{label}</span>
                <span className="mt-auto text-2xl font-bold text-main">{count}</span>
            </button>
        ))}
    </div>
);

export default FilterCards;
