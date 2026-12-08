package com.hspedu.test;

import com.hspedu.hspspringmvc.xml.XMLParser;
import org.junit.Test;

/**
 * @author 韩顺平
 * @version 1.0
 */
public class HspSpringMVCTest {

    @Test
    public void readXML() {

        String basePackage = XMLParser.getBasePackage("hspspringmvc.xml");
        System.out.println("basePackage=" + basePackage);
    }
}
