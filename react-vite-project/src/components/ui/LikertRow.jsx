const LIKERT_OPTIONS = ['TA', 'PA', 'PD', 'TD', 'NA'];

const LikertRow = ({ name, label, value, onChange, optionLabel, children }) => (
    <div className="border-b border-brand/10 py-3">
        <div className="flex flex-col gap-3 md:flex-row md:items-start">
            <p className="flex-1 text-sm text-main">{label}</p>
            <div className="flex shrink-0 gap-4">
                {LIKERT_OPTIONS.map(opt => (
                    <label key={opt} className="flex cursor-pointer flex-col items-center gap-1">
                        <input
                            type="radio"
                            name={name}
                            value={opt}
                            checked={value === opt}
                            onChange={() => onChange(name, opt)}
                            className="accent-brand"
                        />
                        <span className="text-xs font-semibold text-main/60">{optionLabel(opt)}</span>
                    </label>
                ))}
            </div>
        </div>
        {children}
    </div>
);

export default LikertRow;
