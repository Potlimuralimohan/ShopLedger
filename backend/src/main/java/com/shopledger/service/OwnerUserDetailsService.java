package com.shopledger.service;

import com.shopledger.domain.ShopOwner;
import com.shopledger.repo.ShopOwnerRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class OwnerUserDetailsService implements UserDetailsService {
    private final ShopOwnerRepository owners;

    public OwnerUserDetailsService(ShopOwnerRepository owners) {
        this.owners = owners;
    }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        ShopOwner owner = owners.findByEmail(email)
            .orElseThrow(() -> new UsernameNotFoundException("Owner account not found"));
        return User.withUsername(owner.getEmail())
            .password(owner.getPasswordHash())
            .roles("OWNER")
            .build();
    }
}
