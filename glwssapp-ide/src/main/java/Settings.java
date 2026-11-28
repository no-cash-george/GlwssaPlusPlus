import java.util.Locale;

public class Settings
{
    private Language language;
    private boolean devMode;

    public Settings(Language language, boolean devMode)
    {
        this.language = language;
        this.devMode = devMode;
    }

    public Language getLanguage()
    {
        return language;
    }

    public void setLanguage(Language language)
    {
        this.language = language;
    }

    public boolean isDevMode()
    {
        return devMode;
    }

    public void setDevMode(boolean devMode)
    {
        this.devMode = devMode;
    }
}
