package com.example.DBFlow.service;

class Node {
    int data;
    Node next;

    Node(int data) {
        this.data = data;
        this.next = null;
    }
}

public class Algo {
	
	public static void main(String[] args) {
		int position = 0;
		int posData = 99;
		Node list = new Node(0);
		Node current = list;
		current.next = new Node(1);
		current = current.next;
		current.next = new Node(2);
		current = current.next;
		current.next = new Node(3);
		current = current.next;
		current.next = new Node(4);
		
		if(position == 0) {
			Node temp = new Node(posData);
			temp.next = list;
			list = temp;
		}else if(position > 0) {
			Node pos = list;
			for(int i = 1; i <= position; i++) {
				if(i == position) {
					Node temp = new Node(posData);
//					if(true)
//						temp.next = 
				}else {
					pos = pos.next;
				}
			}
		}
		
		while(list != null) {
			System.out.println(list.data);
			list = list.next;
		}
    }
	
}








