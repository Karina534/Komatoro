package org.project.komatoroproductivity.service;

import org.project.komatoroproductivity.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.project.komatoroproductivity.model.User;
import org.project.komatoroproductivity.repository.IUserRepo;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Service
public class UserService implements IUserService{
    private final IUserRepo userRepo;
    @Override
    public User getUserFromUserDetails(org.springframework.security.core.userdetails.UserDetails userDetails) {
        Long id = Long.valueOf(userDetails.getUsername());
        return userRepo.findById(id)
                .orElseThrow(() -> new NotFoundException(id, User.class));
    }
}
