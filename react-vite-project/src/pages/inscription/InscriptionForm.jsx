import { useTranslation } from "react-i18next";
import UserFields from "@/pages/inscription/UserFields";
import {btnPrimary} from "@/styles/classes.js";
import DevFillButtons from "@/dev/DevFillButtons.jsx";
import { fillForm } from "@/dev/fillForm.js";
import { registrationErrorCases, registrationValues } from "@/dev/devData.js";

const InscriptionForm = ({ role, errors, programmes, handleSubmit, handleChange }) => {
  const { t } = useTranslation();

  return (
    <form onSubmit={handleSubmit} onChange={handleChange}>
      <DevFillButtons
        cases={[
          { label: "Remplir (valide)", run: (button) => fillForm(button.form, registrationValues(role)) },
          ...registrationErrorCases(role).map(({ label, values }) => ({
            label,
            run: (button) => fillForm(button.form, values),
          })),
        ]}
      />
      <div className="flex flex-col gap-4">
        <UserFields role={role} errors={errors} programmes={programmes} />
      </div>
      <div>
        <button type="submit" className={`${btnPrimary} btn-primary mt-6`}>
          {t("inscription.submit")}
        </button>
      </div>
    </form>
  );
};

export default InscriptionForm;
