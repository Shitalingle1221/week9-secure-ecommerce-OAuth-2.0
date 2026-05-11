package com.ecommerce.security.oauth2;

import com.ecommerce.model.entity.User;
import com.ecommerce.model.enums.UserStatus;
import com.ecommerce.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    @Autowired
    private ApplicationContext applicationContext;
    private static final Logger log = LoggerFactory.getLogger(CustomOAuth2UserService.class);

    private UserService getUserService() {
        return applicationContext.getBean(UserService.class);
    }

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oauth2User = super.loadUser(userRequest);
        
        try {
            return processOAuth2User(userRequest, oauth2User);
        } catch (Exception ex) {
            log.error("Error processing OAuth2 user", ex);
            throw new OAuth2AuthenticationException("Error processing OAuth2 user");
        }
    }

    private OAuth2User processOAuth2User(OAuth2UserRequest userRequest, OAuth2User oauth2User) {
        String registrationId = userRequest.getClientRegistration().getRegistrationId();
        Map<String, Object> attributes = oauth2User.getAttributes();
        
        OAuth2UserInfo oauth2UserInfo = OAuth2UserInfoFactory.getOAuth2UserInfo(registrationId, attributes);
        
        if (oauth2UserInfo.getEmail().isEmpty()) {
            throw new OAuth2AuthenticationException("Email not found from OAuth2 provider");
        }

        User user = getUserService().findByEmail(oauth2UserInfo.getEmail())
                .map(existingUser -> updateExistingUser(existingUser, oauth2UserInfo))
                .orElse(registerNewUser(oauth2UserInfo, registrationId));

        return new CustomOAuth2User(user, oauth2User.getAttributes());
    }

    private User registerNewUser(OAuth2UserInfo oauth2UserInfo, String provider) {
        User user = new User();
        user.setEmail(oauth2UserInfo.getEmail());
        user.setName(oauth2UserInfo.getName());
        user.setImageUrl(oauth2UserInfo.getImageUrl());
        user.setProvider(provider);
        user.setProviderId(oauth2UserInfo.getId());
        user.setStatus(UserStatus.ACTIVE);
        user.setEmailVerified(true);
        
        log.info("Registering new OAuth2 user: {}", user.getEmail());
        return getUserService().save(user);
    }

    private User updateExistingUser(User existingUser, OAuth2UserInfo oauth2UserInfo) {
        existingUser.setName(oauth2UserInfo.getName());
        existingUser.setImageUrl(oauth2UserInfo.getImageUrl());
        
        log.info("Updating existing OAuth2 user: {}", existingUser.getEmail());
        return getUserService().save(existingUser);
    }
}
