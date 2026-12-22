package com.axiomdevv.chatapp.users;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
public class UserService {


    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User createUser(String username , String email , String passwordHash){
        String normalizedEmail = email.toLowerCase(Locale.ROOT);

        if(userRepository.existsByUsernameIgnoreCase(username) ){
            throw new UsernameTakenException(username);
        }
        if (userRepository.existsByEmail(normalizedEmail)){
            throw new EmailTakenException(normalizedEmail);
        }

        return userRepository.saveAndFlush(new User(username,normalizedEmail,passwordHash));
    }

    @Transactional(readOnly = true)
    public Optional<User> findByUsername(String username){
        return userRepository.findByUsernameIgnoreCase(username);
    }

    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email){
        return userRepository.findByEmail(email.toLowerCase(Locale.ROOT));
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Long id){
        return userRepository.findById(id);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> findByQuery(String query){
        return userRepository.findTop15ByUsernameContainingIgnoreCaseOrderByUsernameAsc(query)
                .stream()
                .map( user -> new UserSummary(user.getId(),user.getUsername()))
                .toList()
                ;
    }

    @Transactional(readOnly = true)
    public boolean existsById(Long id){
        return userRepository.existsById(id);
    }

    @Transactional(readOnly = true)
    public List<UserSummary> findSummariesByIds(Collection<Long> ids){
        return userRepository.findAllById(ids).stream().map(user -> new UserSummary(user.getId(),user.getUsername())).toList();
    }

}
