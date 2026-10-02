package android.net;

public class TestUri extends Uri {
    private final String uriString;

    public TestUri(String uriString) {
        this.uriString = uriString;
    }

    @Override
    public boolean isHierarchical() {
        return true;
    }

    @Override
    public boolean isRelative() {
        return false;
    }

    @Override
    public String toString() {
        return uriString;
    }

    @Override
    public String getScheme() {
        return "content";
    }

    @Override
    public String getSchemeSpecificPart() {
        return "";
    }

    @Override
    public String getEncodedSchemeSpecificPart() {
        return "";
    }

    @Override
    public String getAuthority() {
        return "media";
    }

    @Override
    public String getEncodedAuthority() {
        return "media";
    }

    @Override
    public String getUserInfo() {
        return null;
    }

    @Override
    public String getEncodedUserInfo() {
        return null;
    }

    @Override
    public String getHost() {
        return "media";
    }

    @Override
    public int getPort() {
        return -1;
    }

    @Override
    public String getPath() {
        return uriString;
    }

    @Override
    public String getEncodedPath() {
        return uriString;
    }

    @Override
    public String getQuery() {
        return null;
    }

    @Override
    public String getEncodedQuery() {
        return null;
    }

    @Override
    public String getFragment() {
        return null;
    }

    @Override
    public String getEncodedFragment() {
        return null;
    }

    @Override
    public java.util.List<String> getPathSegments() {
        return java.util.Collections.emptyList();
    }

    @Override
    public String getLastPathSegment() {
        return "";
    }

    @Override
    public Builder buildUpon() {
        return null;
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(android.os.Parcel dest, int flags) {
    }
}
