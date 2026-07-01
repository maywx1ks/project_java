package com.enterprise.repository;


// Repozytorium w pamieci dla listy zasobow, uzywane przez UI i monitoring.
import com.enterprise.model.Resource;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResourceRepository {
    private final List<Resource> resources = new ArrayList<Resource>();

    public synchronized void add(Resource resource) {
        requireValid(resource);
        resources.add(resource);
    }

    public synchronized void update(int index, Resource resource) {
        requireValid(resource);
        checkIndex(index);
        resources.set(index, resource);
    }

    public synchronized void delete(int index) {
        checkIndex(index);
        resources.remove(index);
    }

    public synchronized List<Resource> findAll() {
        return Collections.unmodifiableList(new ArrayList<Resource>(resources));
    }

    public synchronized void replaceAll(List<Resource> newResources) {
        resources.clear();
        if (newResources == null) {
            return;
        }
        for (Resource resource : newResources) {
            requireValid(resource);
            resources.add(resource);
        }
    }

    private void requireValid(Resource resource) {
        if (resource == null) {
            throw new IllegalArgumentException("Resource is required.");
        }
        resource.validate();
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= resources.size()) {
            throw new IndexOutOfBoundsException("Resource index is out of range: " + index);
        }
    }
}

