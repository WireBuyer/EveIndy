package com.wirebuyer.eveindy_backend.security;

import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;

// when the user is made in EveUserService save the dbId to to avoid another lookup when getting a user for a request
// this is stored in the session table (Spring Session JDBC), so it must stay serializable
public class EveOAuth2User extends DefaultOAuth2User {

    private final long dbId;

    public EveOAuth2User(OAuth2User user, long dbId) {
        super(user.getAuthorities(), user.getAttributes(), "CharacterID");
        this.dbId = dbId;
    }

    public long getDbId() {
        return dbId;
    }
}
