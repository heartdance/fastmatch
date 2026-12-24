package com.dogeland.fastmatch.string;

import java.util.ArrayList;
import java.util.List;

public class AddressSet<T> {
    private final List<T> list = new ArrayList<>();

    public boolean add(T t) {
        for (T item : list) {
            if (item == t) {
                return false;
            }
        }
        list.add(t);
        return true;
    }
}
