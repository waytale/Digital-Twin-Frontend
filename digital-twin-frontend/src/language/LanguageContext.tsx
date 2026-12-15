import {
    createContext,
    useContext,
    type ReactNode,
} from "react";
import { translations, type TranslationKey } from "./translations";

type LanguageContextValue = {
    t: (key: TranslationKey) => string;
};

const LanguageContext = createContext<
    LanguageContextValue | undefined
>(undefined);

export function LanguageProvider({
    children,
}: {
    children: ReactNode;
}) {
    const t = (key: TranslationKey) => translations[key];

    return (
        <LanguageContext.Provider value={{ t }}>
            {children}
        </LanguageContext.Provider>
    );
}

export function useLanguage() {
    const context = useContext(LanguageContext);

    if (!context) {
        throw new Error(
            "useLanguage must be used inside LanguageProvider"
        );
    }

    return context;
}
