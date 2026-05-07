package com.movie.cms.config;

import com.movie.cms.entity.*;
import com.movie.cms.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private StorageQuotaRepository quotaRepository;

    @Autowired
    private MovieContentRepository contentRepository;

    @Autowired
    private MediaFileRepository mediaFileRepository;

    @Autowired
    private ContentVersionRepository versionRepository;

    @Autowired
    private ContentDraftRepository draftRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        initUsers();
        initMovieContents();
        initMediaFiles();
        initVersionHistory();
        initDrafts();
        
        System.out.println("===========================================");
        System.out.println("测试数据初始化完成！");
        System.out.println("===========================================");
        System.out.println("测试账号：");
        System.out.println("  admin / 123456 (管理员)");
        System.out.println("  editor / 123456 (编辑员)");
        System.out.println("  viewer / 123456 (普通用户)");
        System.out.println("===========================================");
        System.out.println("测试数据：");
        System.out.println("  - 6部电影内容");
        System.out.println("  - 多个版本历史记录");
        System.out.println("  - 海报、剧照、预告片数据");
        System.out.println("===========================================");
    }

    private void initUsers() {
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("123456"));
            admin.setNickname("系统管理员");
            admin.setRole(User.Role.ADMIN);
            admin.setEnabled(true);
            userRepository.save(admin);
            createQuota(admin.getId(), 10737418240L);
        }

        if (!userRepository.existsByUsername("editor")) {
            User editor = new User();
            editor.setUsername("editor");
            editor.setPassword(passwordEncoder.encode("123456"));
            editor.setNickname("内容编辑");
            editor.setRole(User.Role.EDITOR);
            editor.setEnabled(true);
            userRepository.save(editor);
            createQuota(editor.getId(), 5368709120L);
        }

        if (!userRepository.existsByUsername("viewer")) {
            User viewer = new User();
            viewer.setUsername("viewer");
            viewer.setPassword(passwordEncoder.encode("123456"));
            viewer.setNickname("普通用户");
            viewer.setRole(User.Role.USER);
            viewer.setEnabled(true);
            userRepository.save(viewer);
            createQuota(viewer.getId(), 1073741824L);
        }
    }

    private void createQuota(Long userId, Long totalQuota) {
        StorageQuota quota = new StorageQuota();
        quota.setUserId(userId);
        quota.setTotalQuota(totalQuota);
        quota.setUsedSpace(0L);
        quotaRepository.save(quota);
    }

    private void initMovieContents() {
        // 电影1: 星际穿越
        createMovieIfNotExists(1L, "星际穿越", 
            "在不久的将来，地球环境急剧恶化，沙尘暴肆虐，农作物相继灭绝，人类面临灭绝危机。前NASA宇航员库珀（马修·麦康纳饰）被神秘力量引导，发现了NASA的秘密基地。他被选中执行一项穿越虫洞的太空任务——拉撒路计划，寻找适合人类居住的新星球。库珀必须在拯救人类和与女儿墨菲团聚之间做出艰难抉择。在穿越虫洞后，他们来到了三颗候选星球，经历了时间膨胀、巨浪星球、冰冻星球等惊险旅程...",
            "导演克里斯托弗·诺兰为了追求真实感，聘请了理论物理学家基普·索恩担任科学顾问和执行制片人。电影中的黑洞\"卡冈图雅\"是根据爱因斯坦广义相对论方程精确计算渲染的，这也是电影史上首次科学准确地呈现黑洞形象。为了渲染黑洞，特效团队开发了全新的渲染软件，生成了800TB的数据。诺兰坚持使用IMAX胶片拍摄，电影中约70分钟的画面是用IMAX摄影机拍摄的。汉斯·季默创作的配乐使用了管风琴作为主要乐器，营造出宏大而神圣的氛围。",
            "第87届奥斯卡金像奖最佳视觉效果奖\n第72届金球奖最佳原创配乐提名\n第68届英国电影学院奖最佳视觉效果奖\n土星奖最佳科幻电影\n美国电影学会年度十佳电影",
            "<h1>星际穿越 Interstellar</h1><p><strong>导演：</strong>克里斯托弗·诺兰</p><p><strong>主演：</strong>马修·麦康纳、安妮·海瑟薇、杰西卡·查斯坦</p><p><strong>上映时间：</strong>2014年11月12日</p><h2>剧情简介</h2><p>一部关于爱、时间与人类命运的科幻史诗。在不久的将来，地球环境急剧恶化，人类面临灭绝危机...</p><h2>精彩看点</h2><ul><li>科学顾问基普·索恩确保了物理学的准确性</li><li>黑洞\"卡冈图雅\"的视觉呈现</li><li>时间膨胀效应的震撼演绎</li></ul>",
            MovieContent.ReviewStatus.APPROVED, 3, 1L);

        // 电影2: 盗梦空间
        createMovieIfNotExists(2L, "盗梦空间",
            "道姆·柯布（莱昂纳多·迪卡普里奥饰）是一名技艺高超的\"盗梦者\"，专门潜入他人梦境窃取潜意识中的机密信息。因被指控谋杀妻子，他被迫流亡海外，无法与孩子团聚。日本商人斋藤提出一个交易：如果柯布能完成一项\"植入\"任务——在竞争对手继承人费舍尔的潜意识中植入一个想法，斋藤将帮他洗清罪名。柯布组建了一支精英团队，包括设计师阿里阿德涅、伪装者伊姆斯、药剂师尤瑟夫，以及他的老搭档亚瑟。他们必须深入三层梦境，在梦中之梦中完成这个几乎不可能的任务...",
            "诺兰花了近十年时间完善剧本，最初的灵感来自于他对清醒梦的兴趣。电影中著名的\"旋转走廊\"场景是在一个真实的旋转装置中拍摄的，这个装置长30米，可以360度旋转。演员约瑟夫·高登-莱维特为此进行了数周的训练，所有打斗动作都是真实完成的。巴黎街道折叠的场景结合了实景拍摄和CGI技术，团队在巴黎实地取景后进行数字处理。电影的配乐由汉斯·季默创作，其中著名的\"时间\"主题曲已成为经典。",
            "第83届奥斯卡金像奖最佳摄影奖\n第83届奥斯卡金像奖最佳视觉效果奖\n第83届奥斯卡金像奖最佳音效剪辑奖\n第83届奥斯卡金像奖最佳音响效果奖\n第68届金球奖最佳原创配乐提名",
            "<h1>盗梦空间 Inception</h1><p><strong>导演：</strong>克里斯托弗·诺兰</p><p><strong>主演：</strong>莱昂纳多·迪卡普里奥、约瑟夫·高登-莱维特、艾伦·佩吉</p><h2>梦境层级</h2><ol><li>第一层：雨中城市（尤瑟夫的梦）</li><li>第二层：酒店（亚瑟的梦）</li><li>第三层：雪山堡垒（伊姆斯的梦）</li><li>迷失域（Limbo）</li></ol>",
            MovieContent.ReviewStatus.APPROVED, 2, 1L);

        // 电影3: 肖申克的救赎
        createMovieIfNotExists(3L, "肖申克的救赎",
            "1947年，年轻有为的银行家安迪·杜弗雷因（蒂姆·罗宾斯饰）被指控谋杀妻子及其情人，尽管他坚称无辜，仍被判处两个无期徒刑，送入肖申克监狱。在这座高墙之内，安迪结识了黑人囚犯瑞德（摩根·弗里曼饰），一个能搞到任何东西的\"万能商人\"。起初，安迪显得格格不入，但他凭借自己的智慧和毅力，逐渐赢得了狱友和狱警的尊重。他帮助狱警处理税务问题，为监狱建立图书馆，教年轻囚犯读书识字。然而，安迪心中始终怀揣着一个秘密计划——用近二十年时间，用一把小锤子挖出了一条通往自由的隧道...",
            "电影改编自斯蒂芬·金1982年的中篇小说《丽塔·海华丝与肖申克的救赎》。拍摄地点选在俄亥俄州的曼斯菲尔德监狱（Ohio State Reformatory），这座建于1886年的监狱为电影提供了完美的哥特式背景。导演弗兰克·德拉邦特最初只有2500万美元的预算，但他坚持要在真实的监狱中拍摄。蒂姆·罗宾斯和摩根·弗里曼的精彩演绎使这部电影成为影史经典。电影上映时票房平平，但在录像带和DVD时代获得了巨大成功，最终成为影史最受欢迎的电影之一。",
            "第67届奥斯卡金像奖7项提名（最佳影片、最佳男主角、最佳改编剧本等）\nIMDb评分第一名（长期保持9.3分）\n美国电影学会百年百大电影\n美国国家电影保护局收录",
            "<h1>肖申克的救赎 The Shawshank Redemption</h1><p><strong>导演：</strong>弗兰克·德拉邦特</p><p><strong>主演：</strong>蒂姆·罗宾斯、摩根·弗里曼</p><blockquote>\"希望是个好东西，也许是世上最好的东西，好东西永远不会消逝。\"</blockquote><h2>经典台词</h2><ul><li>Get busy living, or get busy dying.</li><li>Fear can hold you prisoner. Hope can set you free.</li></ul>",
            MovieContent.ReviewStatus.PENDING, 1, 2L);

        // 电影4: 阿甘正传
        createMovieIfNotExists(4L, "阿甘正传",
            "阿甘（汤姆·汉克斯饰）出生在美国南方阿拉巴马州的一个小镇，他的智商只有75，但他的母亲告诉他：\"你和别人没有什么不同。\"在母亲的鼓励下，阿甘凭借着单纯善良的心和惊人的奔跑天赋，经历了美国历史上最动荡的几十年。他成为橄榄球明星、越战英雄、乒乓球外交使者、捕虾船长、亿万富翁...他见证了猫王、约翰·列侬、尼克松等历史人物，参与了越战、水门事件、反战运动等重大历史事件。然而，他一生最大的愿望，只是和青梅竹马的珍妮在一起...",
            "导演罗伯特·泽米吉斯使用了当时最先进的CGI技术，将汤姆·汉克斯\"植入\"到历史影像中，让阿甘与肯尼迪、约翰逊、尼克松等总统\"握手\"。汤姆·汉克斯为了演好这个角色，研究了大量智力障碍者的行为特征，他的表演既不夸张也不做作。电影中阿甘奔跑穿越美国的场景在犹他州、亚利桑那州等多地实景拍摄。配乐使用了大量60-70年代的经典歌曲，完美还原了那个时代的氛围。",
            "第67届奥斯卡金像奖最佳影片\n第67届奥斯卡金像奖最佳导演\n第67届奥斯卡金像奖最佳男主角\n第67届奥斯卡金像奖最佳改编剧本\n第67届奥斯卡金像奖最佳剪辑\n第67届奥斯卡金像奖最佳视觉效果",
            "<h1>阿甘正传 Forrest Gump</h1><p><strong>导演：</strong>罗伯特·泽米吉斯</p><p><strong>主演：</strong>汤姆·汉克斯、罗宾·怀特</p><blockquote>\"生活就像一盒巧克力，你永远不知道下一颗是什么味道。\"</blockquote>",
            MovieContent.ReviewStatus.APPROVED, 1, 1L);

        // 电影5: 泰坦尼克号
        createMovieIfNotExists(5L, "泰坦尼克号",
            "1912年4月，被称为\"永不沉没\"的豪华邮轮泰坦尼克号从英国南安普顿启航，驶向美国纽约。船上，穷画家杰克（莱昂纳多·迪卡普里奥饰）在一场赌博中赢得了三等舱船票。富家女露丝（凯特·温斯莱特饰）则被母亲安排嫁给富有但傲慢的卡尔。在一次露丝试图跳海自杀时，杰克救了她，两人由此相识相爱。然而，在航行的第四天夜晚，泰坦尼克号撞上冰山，这艘巨轮开始缓缓沉没。在生死关头，杰克和露丝的爱情经受了最严峻的考验...",
            "导演詹姆斯·卡梅隆为了拍摄这部电影，在墨西哥建造了一艘几乎与原船等比例的泰坦尼克号模型（约为原船的90%大小）。他还亲自潜入大西洋海底，拍摄了真实的泰坦尼克号残骸。电影的制作成本高达2亿美元，是当时最昂贵的电影。席琳·迪翁演唱的主题曲《My Heart Will Go On》成为全球热门金曲。电影上映后创造了票房奇迹，全球票房超过18亿美元，保持了12年的票房纪录。",
            "第70届奥斯卡金像奖最佳影片\n第70届奥斯卡金像奖最佳导演\n第70届奥斯卡金像奖最佳剪辑\n第70届奥斯卡金像奖最佳原创配乐\n第70届奥斯卡金像奖最佳原创歌曲\n共获得11项奥斯卡奖，追平《宾虚》纪录",
            "<h1>泰坦尼克号 Titanic</h1><p><strong>导演：</strong>詹姆斯·卡梅隆</p><p><strong>主演：</strong>莱昂纳多·迪卡普里奥、凯特·温斯莱特</p><p><strong>上映时间：</strong>1997年12月19日</p><blockquote>\"You jump, I jump.\"</blockquote>",
            MovieContent.ReviewStatus.APPROVED, 1, 1L);

        // 电影6: 千与千寻
        createMovieIfNotExists(6L, "千与千寻",
            "10岁的少女千寻（荻野千寻）随父母搬家途中，误入了一个神秘的隧道，来到了一个奇异的小镇。父母因贪吃神灵的食物而变成了猪，千寻为了救回父母，不得不留在这个由汤婆婆掌管的澡堂工作。在这里，她被夺去了名字，只能叫\"千\"。在神秘少年白龙的帮助下，千寻逐渐适应了这个充满妖怪和神灵的世界。她遇到了无脸男、锅炉爷爷、小玲等各种角色，经历了种种考验。最终，千寻凭借自己的善良和勇气，不仅救回了父母，也帮助白龙找回了自己的名字和记忆...",
            "宫崎骏创作这部电影的灵感来自于他朋友的10岁女儿。他希望创作一部专门给10岁女孩看的电影，讲述一个普通女孩如何在困境中成长。电影中的澡堂设计参考了日本江户时代的建筑风格，融合了东西方的元素。无脸男这个角色最初只是一个配角，但在制作过程中逐渐成为重要角色。电影的配乐由久石让创作，主题曲《永远同在》成为经典。这部电影在日本创造了304亿日元的票房纪录，保持了近20年。",
            "第75届奥斯卡金像奖最佳动画长片\n第52届柏林国际电影节金熊奖\n日本电影学院奖最佳影片\n日本票房冠军（保持近20年）\n全球票房超过3.5亿美元",
            "<h1>千与千寻 千と千尋の神隠し</h1><p><strong>导演：</strong>宫崎骏</p><p><strong>配乐：</strong>久石让</p><p><strong>制作：</strong>吉卜力工作室</p><h2>主要角色</h2><ul><li>千寻（荻野千寻）- 10岁少女</li><li>白龙（赈早见琥珀主）- 神秘少年</li><li>汤婆婆 - 澡堂主人</li><li>无脸男 - 神秘的黑影</li></ul>",
            MovieContent.ReviewStatus.DRAFT, 1, 2L);
    }

    private void createMovieIfNotExists(Long movieId, String title, String plotSummary, 
            String behindScenes, String awards, String fullContent, 
            MovieContent.ReviewStatus status, int version, Long createdBy) {
        if (!contentRepository.existsByMovieId(movieId)) {
            MovieContent content = new MovieContent();
            content.setMovieId(movieId);
            content.setTitle(title);
            content.setPlotSummary(plotSummary);
            content.setBehindScenes(behindScenes);
            content.setAwards(awards);
            content.setFullContent(fullContent);
            content.setContentType(MovieContent.ContentType.RICH_TEXT);
            content.setReviewStatus(status);
            content.setVersion(version);
            content.setCreatedBy(createdBy);
            contentRepository.save(content);
        }
    }

    private void initMediaFiles() {
        initMovieMedia(1L, "星际穿越", "interstellar", 5, true);
        initMovieMedia(2L, "盗梦空间", "inception", 4, true);
        initMovieMedia(3L, "肖申克的救赎", "shawshank", 3, false);
        initMovieMedia(4L, "阿甘正传", "forrest_gump", 4, true);
        initMovieMedia(5L, "泰坦尼克号", "titanic", 6, true);
        initMovieMedia(6L, "千与千寻", "spirited_away", 5, true);
    }

    private void initMovieMedia(Long movieId, String movieName, String prefix, int stillCount, boolean hasTrailer) {
        if (!mediaFileRepository.findByMovieIdOrderBySortOrder(movieId).isEmpty()) {
            return;
        }

        // 竖版海报
        MediaFile posterV = new MediaFile();
        posterV.setMovieId(movieId);
        posterV.setMediaType(MediaFile.MediaType.POSTER_VERTICAL);
        posterV.setOriginalName(prefix + "_poster_v.jpg");
        posterV.setStoragePath("images/demo/" + prefix + "_poster_v.jpg");
        posterV.setUrl("https://picsum.photos/seed/" + prefix + "v/400/600");
        posterV.setThumbnailUrl("https://picsum.photos/seed/" + prefix + "v/200/300");
        posterV.setFileSize(256000L);
        posterV.setMimeType("image/jpeg");
        posterV.setWidth(400);
        posterV.setHeight(600);
        posterV.setSortOrder(0);
        posterV.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
        posterV.setCreatedBy(1L);
        mediaFileRepository.save(posterV);

        // 横版海报
        MediaFile posterH = new MediaFile();
        posterH.setMovieId(movieId);
        posterH.setMediaType(MediaFile.MediaType.POSTER_HORIZONTAL);
        posterH.setOriginalName(prefix + "_poster_h.jpg");
        posterH.setStoragePath("images/demo/" + prefix + "_poster_h.jpg");
        posterH.setUrl("https://picsum.photos/seed/" + prefix + "h/800/400");
        posterH.setThumbnailUrl("https://picsum.photos/seed/" + prefix + "h/400/200");
        posterH.setFileSize(320000L);
        posterH.setMimeType("image/jpeg");
        posterH.setWidth(800);
        posterH.setHeight(400);
        posterH.setSortOrder(1);
        posterH.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
        posterH.setCreatedBy(1L);
        mediaFileRepository.save(posterH);

        // 剧照
        for (int i = 1; i <= stillCount; i++) {
            MediaFile still = new MediaFile();
            still.setMovieId(movieId);
            still.setMediaType(MediaFile.MediaType.STILL);
            still.setOriginalName(prefix + "_still_" + i + ".jpg");
            still.setStoragePath("images/demo/" + prefix + "_still_" + i + ".jpg");
            still.setUrl("https://picsum.photos/seed/" + prefix + i + "/800/450");
            still.setThumbnailUrl("https://picsum.photos/seed/" + prefix + i + "/400/225");
            still.setFileSize(180000L + i * 10000);
            still.setMimeType("image/jpeg");
            still.setWidth(800);
            still.setHeight(450);
            still.setGroupName("精选剧照");
            still.setSortOrder(i + 1);
            still.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
            still.setCreatedBy(1L);
            mediaFileRepository.save(still);
        }

        // 预告片
        if (hasTrailer) {
            MediaFile trailer = new MediaFile();
            trailer.setMovieId(movieId);
            trailer.setMediaType(MediaFile.MediaType.TRAILER);
            trailer.setOriginalName(prefix + "_trailer.mp4");
            trailer.setStoragePath("videos/demo/" + prefix + "_trailer.mp4");
            trailer.setUrl("https://www.w3schools.com/html/mov_bbb.mp4");
            trailer.setThumbnailUrl("https://picsum.photos/seed/" + prefix + "t/400/225");
            trailer.setFileSize(52428800L);
            trailer.setMimeType("video/mp4");
            trailer.setWidth(1920);
            trailer.setHeight(1080);
            trailer.setDuration(120L + movieId * 10);
            trailer.setSortOrder(0);
            trailer.setProcessStatus(MediaFile.ProcessStatus.COMPLETED);
            trailer.setCreatedBy(1L);
            mediaFileRepository.save(trailer);
        }
    }

    private void initVersionHistory() {
        // 为星际穿越添加多个版本历史
        if (versionRepository.findByMovieIdOrderByVersionDesc(1L).isEmpty()) {
            MovieContent mc1 = contentRepository.findByMovieId(1L).orElse(null);
            if (mc1 != null) {
                createVersion(1L, mc1.getId(), 1, "<h1>星际穿越</h1><p>初始版本内容</p>", "创建初始内容", 1L);
                createVersion(1L, mc1.getId(), 2, "<h1>星际穿越</h1><p>添加了剧情简介</p><h2>剧情简介</h2><p>在不久的将来...</p>", "添加剧情简介", 1L);
                createVersion(1L, mc1.getId(), 3, "<h1>星际穿越 Interstellar</h1><p>完善了所有内容</p>", "完善内容，添加英文标题", 2L);
            }
        }

        // 为盗梦空间添加版本历史
        if (versionRepository.findByMovieIdOrderByVersionDesc(2L).isEmpty()) {
            MovieContent mc2 = contentRepository.findByMovieId(2L).orElse(null);
            if (mc2 != null) {
                createVersion(2L, mc2.getId(), 1, "<h1>盗梦空间</h1><p>初始版本</p>", "创建初始内容", 1L);
                createVersion(2L, mc2.getId(), 2, "<h1>盗梦空间 Inception</h1><p>添加梦境层级说明</p>", "添加梦境层级详解", 1L);
            }
        }
    }

    private void createVersion(Long movieId, Long contentId, int version, String content, String changeLog, Long createdBy) {
        ContentVersion v = new ContentVersion();
        v.setMovieId(movieId);
        v.setContentId(contentId);
        v.setVersion(version);
        v.setContent(content);
        v.setChangeLog(changeLog);
        v.setCreatedBy(createdBy);
        versionRepository.save(v);
    }

    private void initDrafts() {
        // 为肖申克的救赎添加草稿
        if (draftRepository.findByMovieIdAndUserId(3L, 2L).isEmpty()) {
            ContentDraft draft = new ContentDraft();
            draft.setMovieId(3L);
            draft.setUserId(2L);
            draft.setContent("{\"plotSummary\":\"这是编辑中的草稿内容...\",\"behindScenes\":\"幕后故事草稿\",\"awards\":\"获奖记录草稿\",\"fullContent\":\"<p>草稿内容</p>\"}");
            draftRepository.save(draft);
        }
    }
}
