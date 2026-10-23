package com.wirebuyer.eveindy_backend.security;

import com.wirebuyer.eveindy_backend.security.entity.EveUser;
import com.wirebuyer.eveindy_backend.security.repo.EveUserRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

@Service
public class EveUserService extends DefaultOAuth2UserService {

    private final EveUserRepository eveUserRepository;

    public EveUserService(EveUserRepository eveUserRepository) {
        this.eveUserRepository = eveUserRepository;
    }

    @Override
    public EveOAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauthUser = super.loadUser(userRequest);
        long eveId = Long.parseLong(oauthUser.getName());
        String ownerHash = oauthUser.getAttribute("CharacterOwnerHash");
        String name = oauthUser.getAttribute("CharacterName");

        EveUser user = eveUserRepository.findByEveIdAndCharacterOwnerHash(eveId, ownerHash)
                .orElseGet(() -> eveUserRepository.save(new EveUser(eveId, ownerHash, name)));
        if (!user.getName().equals(name)) {
            user.setName(name);
            user = eveUserRepository.save(user);
        }

        return new EveOAuth2User(oauthUser, user.getId());
    }

}
