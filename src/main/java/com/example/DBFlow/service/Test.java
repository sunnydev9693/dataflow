package com.example.DBFlow.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public class Test {
	public static void main(String arg[]) {
		
		String str1 = "Hello To All";
		Integer[] sum = {12, 45, 78, 34, 56, 90, 23, 67, 89, 14, 29, 61, 72, 38, 50};
		
		Map<String,Integer> mp = new HashMap<>();
		mp.put("sds",33); mp.put("ddd",43);	mp.put("fff",12); mp.put("ggg",66);
		mp.put("rrr",77);mp.put("jjj",88);
		
		List<Emp> emp = List.of(new Emp(1, "Test1", 5000d),new Emp(2, "Test2", 6000d),
				new Emp(3, "Test3", 7000d), new Emp(4, "Test4", 8000d));
		
		List<Integer> l = Arrays.asList(66, 22, 22, 33, 44, 55, 1, 1, 56, -33);
		List<List<Integer>> l2 = Arrays.asList(Arrays.asList(66,22,33,44,55,1,1,56),Arrays.asList(66,22,33,44,55,1,56));
		List<String> str = Arrays.asList("abc","Xyz","OMO","dfd","fdfd","fdfd","aba");
		
		Map<Character, Long> result = str1.chars().mapToObj(c -> (char)c)
				.collect(Collectors.groupingBy((k -> k), Collectors.counting())).entrySet()
				.stream().filter(v -> v.getValue() >1).collect(Collectors.toMap(e -> e.getKey(), v -> v.getValue()));
		
		System.out.println(result);
		
		
	}
}























