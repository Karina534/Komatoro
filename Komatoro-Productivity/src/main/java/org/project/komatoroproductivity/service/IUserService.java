package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.model.User;
import org.springframework.security.core.userdetails.UserDetails;

public interface IUserService {
    User getUserFromUserDetails(UserDetails userDetails);
}
