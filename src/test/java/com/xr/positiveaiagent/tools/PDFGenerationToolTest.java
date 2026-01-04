package com.xr.positiveaiagent.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;

public class PDFGenerationToolTest {

    @Test
    public void testGeneratePDF() {
        PDFGenerationTool tool = new PDFGenerationTool();
        String fileName = "马斯克成史上首位身家超7000亿美元的富豪.pdf";
        String content = "IT之家 12 月 21 日消息，在成为全球首位身家突破 6000 亿美元的富豪仅四天后，埃隆・马斯克于当地时间周五再度刷新纪录，成为史上第一位身家达 7000 亿美元的人。此前特拉华州最高法院推翻了下级法院的一项裁决，该裁决曾宣布马斯克持有的价值 1390 亿美元的特斯拉股票期权无效。据《福布斯》估算，在上诉成功后，马斯克的身家现已达到创纪录的 7490 亿美元（IT之家注：现汇率约合 5.28 万亿元人民币）。\n" +
                "\n" +
                "薪酬方案裁决落地，马斯克成史上首位身家超7000亿美元的富豪\n" +
                "自 2024 年 1 月起，《福布斯》一直将这部分特斯拉股票期权的估值折价 50%。当时特拉华州衡平法院裁定，2018 年特斯拉向马斯克授予该股票期权的流程存在不公，原因是马斯克对特斯拉董事会拥有控制权。而特拉华州最高法院于当地时间周五判定，“撤销该股票期权属于不当补救措施”，此后《福布斯》取消了这一折价，使得马斯克的净资产估值由此增加 695 亿美元。\n" +
                "\n" +
                "裁决生效后，特斯拉重新成为马斯克旗下价值最高的资产。除上述股票期权外，他还持有这家电动汽车制造商 12% 的普通股，价值 1990 亿美元，这让他在特斯拉的持股总价值达到 3380 亿美元（现汇率约合 2.38 万亿元人民币）。值得一提的是，这还未计入特斯拉在去年 11 月授予马斯克的另一笔创纪录薪酬方案 —— 若特斯拉能达成“雄心勃勃的突破性目标”（例如在未来十年内将市值提升逾八倍），马斯克有望通过该方案额外获得最高 1 万亿美元的股票收益（该数值未扣除税费以及解锁限制性股票所需的成本）。";
        String result = tool.generatePDF(fileName, content);
        assertNotNull(result);
    }
}
