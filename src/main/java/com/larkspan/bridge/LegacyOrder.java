package com.larkspan.bridge;

import java.io.StringReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

/**
 * An order as erp-order-service announces it on OrderSubmitted:
 * {@code <OrderSubmitted orderNumber=".." customerNo=".." total=".." source=".."><Line sku=".." quantity=".." unitPrice=".."/>…}
 */
public record LegacyOrder(String orderNumber, String customerNo, BigDecimal total, List<Line> lines) {

    public record Line(String sku, int quantity) {
    }

    public static LegacyOrder parse(String xml) {
        Element root;
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
            root = f.newDocumentBuilder().parse(new InputSource(new StringReader(xml))).getDocumentElement();
        } catch (Exception e) {
            throw new IllegalArgumentException("unreadable OrderSubmitted message", e);
        }
        if (!"OrderSubmitted".equals(root.getTagName())) {
            throw new IllegalArgumentException("not an OrderSubmitted message: <" + root.getTagName() + ">");
        }
        List<Line> lines = new ArrayList<>();
        NodeList nodes = root.getElementsByTagName("Line");
        for (int i = 0; i < nodes.getLength(); i++) {
            Element line = (Element) nodes.item(i);
            lines.add(new Line(line.getAttribute("sku"), Integer.parseInt(line.getAttribute("quantity"))));
        }
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("OrderSubmitted " + root.getAttribute("orderNumber") + " has no lines");
        }
        return new LegacyOrder(root.getAttribute("orderNumber"), root.getAttribute("customerNo"),
                new BigDecimal(root.getAttribute("total")), List.copyOf(lines));
    }
}
