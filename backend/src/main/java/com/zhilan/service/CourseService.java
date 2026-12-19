package com.zhilan.service;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CourseService {
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(course("数据结构与算法", "CS201", "面向程序设计与算法基础，覆盖线性表、树、图、查找与排序。",
                List.of("线性表、栈与队列", "树与二叉树", "二叉树遍历", "哈夫曼树", "图与最短路径", "查找与排序", "动态规划入门")));
        list.add(course("Java 程序设计", "CS202", "围绕面向对象、集合框架、异常处理与并发基础。",
                List.of("类与对象", "继承与多态", "集合框架", "异常处理", "泛型", "并发基础", "JVM 入门")));
        list.add(course("计算机网络", "CS301", "理解五层模型与常见协议的工作过程。",
                List.of("五层模型", "HTTP 与 HTTPS", "TCP 三次握手", "TCP 拥塞控制", "DNS 解析", "路由与转发")));
        list.add(course("操作系统", "CS302", "进程、线程、调度、同步、内存与文件系统。",
                List.of("进程与线程", "CPU 调度", "同步与互斥", "死锁", "虚拟内存", "文件系统")));
        list.add(course("数据库原理", "CS303", "关系模型、SQL、索引、事务与并发控制。",
                List.of("关系模型与范式", "SQL 查询", "B+ 树索引", "事务与隔离级别", "并发控制", "查询优化")));
        list.add(course("计算机组成原理", "CS101", "数制编码、存储层次、指令执行与 CPU 数据通路。",
                List.of("数制与编码", "补码运算", "存储层次", "指令执行过程", "CPU 数据通路", "流水线入门")));
        return list;
    }

    private Map<String, Object> course(String name, String code, String desc, List<String> topics) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("name", name);
        map.put("code", code);
        map.put("description", desc);
        map.put("topics", topics);
        return map;
    }
}