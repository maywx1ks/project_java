package com.enterprise.monitoring;


// Wspolny interfejs dla wszystkich klas sprawdzajacych zasoby.
import com.enterprise.model.Resource;

public interface ResourceChecker {
    CheckResult check(Resource resource);
}

