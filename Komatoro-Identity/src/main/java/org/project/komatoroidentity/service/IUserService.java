package org.project.komatoroidentity.service;

import org.project.komatoroidentity.dto.request.ChangeEmail;
import org.project.komatoroidentity.dto.request.Registration;
import org.project.komatoroidentity.dto.response.Photo;
import org.project.komatoroidentity.dto.response.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

public interface IUserService {
    User registration(Registration userCreateDTO, Locale locale);
    User getById(UserDetails userDetails);
    Long getUserIdFromUserDetails(UserDetails userDetails);
    org.project.komatoroidentity.model.User getUserFromUserDetails(UserDetails userDetails);
    String uploadPhoto(UserDetails userDetails, MultipartFile file);
    Photo getPhoto(UserDetails userDetails);
    void removePhoto(UserDetails userDetails);
    String changeEmail(UserDetails userDetails, ChangeEmail changeEmail, Locale locale);
}
