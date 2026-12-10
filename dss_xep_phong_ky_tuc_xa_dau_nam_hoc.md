# Hệ trợ giúp quyết định xét duyệt và phân bổ chỗ ở ký túc xá sinh viên đầu năm học

**Mục đích:** hỗ trợ Ban quản lý ký túc xá (KTX) quyết định sinh viên nào được cấp chỗ, được bố trí vào phòng nào, và lựa chọn chính sách phân bổ phù hợp khi nguồn cung có hạn.

**Câu hỏi xuyên suốt:** Cùng một tập hồ sơ đầu năm học và một quỹ phòng cố định, nếu nhà trường chuyển từ ưu tiên thành tích học tập sang hỗ trợ sinh viên khó khăn, tân sinh viên hoặc sinh viên đang ở KTX, những ai sẽ được nhận, những ai phải chờ, và mức độ phù hợp phòng thay đổi như thế nào?

Tài liệu đặc tả phạm vi của một bài tập lớn môn Hệ trợ giúp quyết định (DSS), không phải hệ thống quản lý KTX hoàn chỉnh. Các số liệu, thang điểm và chính sách dưới đây là giả định thiết kế, không phải quy chế chính thức của trường cụ thể.

## 1. Mô tả bài toán

### 1.1. Bối cảnh và chủ thể ra quyết định

Vào đầu năm học, trường đại học mở đợt đăng ký KTX tập trung cho sinh viên toàn trường. Nhà trường có nhiều tòa nhà với các phòng khác nhau về sức chứa, phân loại nam/nữ, giá thuê, vị trí và điều kiện sinh hoạt. Một phần chỗ ở có thể đã được cam kết hoặc đang không sử dụng được vì bảo trì.

Cùng thời điểm đó, tân sinh viên nhập học cần ổn định nơi ở; sinh viên đang học có thể muốn chuyển từ nhà trọ vào KTX; sinh viên đã ở KTX năm trước muốn gia hạn hoặc đổi phòng. Nhu cầu có thể vượt số chỗ khả dụng, và ngay cả khi còn chỗ trống, chưa chắc các chỗ đó phù hợp với giới tính, ngân sách hoặc nhu cầu tiếp cận của người đang chờ.

Chủ thể ra quyết định là **Ban quản lý KTX, đại diện nhà trường**. Sinh viên là đối tượng được xét duyệt và cung cấp nguyện vọng. Nhà trường xem KTX là dịch vụ hỗ trợ giáo dục; không lấy tối đa hóa lợi nhuận làm mục tiêu chính.

Ví dụ về một đợt phân bổ giả định dùng để thiết kế dữ liệu demo:

| Đại lượng | Quy mô |
|---|---:|
| Tòa nhà | 5 |
| Phòng | 160 (40 phòng 4 người, 80 phòng 6 người, 40 phòng 8 người) |
| Sức chứa thiết kế | 960 chỗ |
| Chỗ thuộc phòng bảo trì (10 phòng, 6 chỗ/phòng) | 60 |
| Chỗ đã cam kết trong phòng hoạt động | 100 |
| Chỗ có thể phân bổ | 800 |
| Hồ sơ hợp lệ | 1.200 |
| Tân sinh viên đăng ký mới | 500 |
| Sinh viên đang học đăng ký mới | 300 |
| Sinh viên gia hạn | 350 |
| Sinh viên chuyển phòng | 50 |

Tối đa 800/1.200 hồ sơ được cấp chỗ; ít nhất 400 hồ sơ phải chờ, và con số thực tế có thể cao hơn do các điều kiện phù hợp. Đây là quy mô minh họa, chưa phải kết quả chạy thuật toán.

### 1.2. Phân loại đối tượng

| Nhóm | Tình huống đầu năm học | Dữ liệu và nhu cầu đặc trưng |
|---|---|---|
| Tân sinh viên đăng ký mới | Vừa trúng tuyển, chưa có chỗ KTX | Điểm xét tuyển, phương thức tuyển sinh, hoàn cảnh, khoảng cách; chưa có GPA/CPA |
| Sinh viên đang học đăng ký mới | Chưa được cấp chỗ cho năm học mới, có thể đang thuê trọ | CPA hiện tại, hoàn cảnh, ngân sách, nguyện vọng |
| Sinh viên gia hạn | Đã ở KTX, muốn tiếp tục thuê khi kỳ thuê cũ kết thúc | CPA, phòng cũ, điều kiện gia hạn, mong muốn giữ phòng |
| Sinh viên chuyển phòng | Đã ở KTX, muốn đổi phòng trong đợt cấp chỗ mới | CPA, phòng cũ, ngân sách và nguyện vọng mới; có thể chấp nhận giữ phòng cũ nếu không đổi được |

Tân sinh viên/sinh viên đang học là phân loại theo giai đoạn học tập; NEW/RENEWAL/TRANSFER là phân loại hồ sơ thuê. Trong demo, tân sinh viên đăng ký NEW. Không đồng nhất sinh viên cũ với sinh viên đã ở KTX: sinh viên đang học vẫn có thể đăng ký NEW.

### 1.3. Vấn đề nghiệp vụ và các mục tiêu xung đột

| Mục tiêu quản lý | Ý nghĩa |
|---|---|
| Tận dụng chỗ ở | Cấp chỗ cho nhiều sinh viên nhất trong các điều kiện cho phép |
| Thành tích học tập | Khuyến khích kết quả tuyển sinh và học tập tốt |
| Hỗ trợ kinh tế – xã hội | Giúp sinh viên khó khăn và đối tượng chính sách tiếp cận chỗ ở |
| Khoảng cách địa lý | Hỗ trợ sinh viên xa nhà, khó đi lại hằng ngày |
| Hỗ trợ tân sinh viên | Giúp sinh viên mới ổn định khi nhập học |
| Duy trì chỗ ở | Hạn chế gián đoạn sinh hoạt của người đã ở KTX |
| Phù hợp nguyện vọng | Bố trí phòng phù hợp với giá, vị trí, loại phòng và tiện nghi |

Các mục tiêu không phải lúc nào cũng đồng thuận. Ví dụ, ưu tiên tân sinh viên có thể giảm cơ hội gia hạn của sinh viên cũ; ưu tiên học tập có thể giảm tỷ lệ hỗ trợ hộ nghèo; cấp phòng giá rẻ cho người có nhiều lựa chọn có thể khiến người ngân sách thấp không còn phòng phù hợp. Cũng có thể đánh đổi một phần điểm ưu tiên xét duyệt để đạt mức phù hợp phòng tốt hơn mà vẫn cấp cùng số chỗ.

Hệ thống phải cho thấy các đánh đổi này qua số liệu và danh sách cụ thể, thay vì áp đặt một bộ trọng số duy nhất.

### 1.4. Các quyết định và quy trình nghiệp vụ

1. **Chuẩn bị đợt đầu năm:** xác nhận quỹ phòng, giá thuê, phòng bảo trì, chỗ đã cam kết; công bố thời gian và điều kiện đăng ký.
2. **Tiếp nhận và kiểm tra hồ sơ:** phân loại sinh viên, xác minh dữ liệu học tập, hoàn cảnh, điều kiện thuê và nguyện vọng. Hồ sơ sai hoặc thiếu dữ liệu được xử lý trước khi đưa vào bộ giải.
3. **Thiết lập chính sách:** Ban quản lý lựa chọn trọng số mục tiêu và chỉ tiêu nhóm (nếu áp dụng).
4. **Xét duyệt và phân bổ đồng thời:** xác định ai được cấp chỗ và phòng nào phù hợp; sinh danh sách chờ.
5. **So sánh phương án:** thay đổi chính sách trên cùng dữ liệu, xem số lượng được nhận, tỷ lệ hỗ trợ từng nhóm, mức phù hợp phòng và các hồ sơ đổi trạng thái.
6. **Phê duyệt:** chọn một phương án chính thức; kết quả được lưu và có thể xuất danh sách theo phòng.

Hai quyết định xét duyệt và gán phòng phải được liên kết vì không thể nhận một sinh viên nếu không có cách bố trí phòng khả thi. Người quản lý giữ quyền quyết định cuối cùng.

### 1.5. Phạm vi và giả định

- Một đợt phân bổ tập trung đầu năm học, với một khoảng thuê chung (ví dụ cả năm học hoặc kỳ thuê đầu năm do trường quy định). Không lập lịch thuê theo ngày hoặc xử lý nhiều khoảng thuê chồng lấn.
- Mỗi sinh viên có tối đa một hồ sơ trong đợt và được cấp tối đa một chỗ; chỉ phân bổ đến mức phòng, không quản lý từng giường.
- Phòng được phân loại nam/nữ cố định trước khi tối ưu. Mô hình demo sử dụng hai nhóm quản lý này; các trường hợp cần bố trí khác được xử lý ngoài demo theo chính sách nhà trường.
- Sinh viên gia hạn/chuyển phòng đang xét là người có kỳ thuê trước kết thúc trước khi bắt đầu kỳ thuê mới. Họ không mặc nhiên có quyền giữ phòng, trừ các chỗ đã được cam kết riêng.
- Chỗ đã cam kết trong kỳ mới không được cấp lại. Quản lý nhập `ROOM.reserved_slots` cho đợt đang xét; người đã được cam kết không tham gia xét duyệt lại. Không tính chỗ của hồ sơ gia hạn/chuyển phòng đang xét vào số này.
- Không quản lý hợp đồng, tiền thuê, điện nước, ghép bạn cùng phòng, hay lịch sử nhiều năm. Dữ liệu hiện trạng được xác nhận thủ công trước khi chạy.
- Hồ sơ hợp lệ đã được xác minh, bao gồm tình trạng còn theo học hoặc đã xác nhận nhập học, điều kiện thuê và gia hạn theo quy định giả định.

## 2. Mô hình hóa biến môi trường và tham số điều khiển

Biến môi trường mô tả trạng thái thực tế tại thời điểm ra quyết định. Chúng được đọc từ CSDL và giữ cố định khi so sánh các chính sách trên cùng một đợt xét duyệt.

### 2.1. Đặc điểm sinh viên

| Dữ liệu | Ý nghĩa đối với quyết định | Nguồn |
|---|---|---|
| Giới tính | Điều kiện phù hợp với phòng | STUDENT |
| Năm nhập học | Xác định tân sinh viên | STUDENT |
| Ngành học | Thông tin nghiệp vụ, thống kê | STUDENT |
| Quê quán, khoảng cách tới trường | Mức độ cần hỗ trợ chỗ ở | STUDENT |
| Hoàn cảnh kinh tế | Ưu tiên hỗ trợ xã hội | STUDENT |
| Diện chính sách | Xác định đối tượng cần hỗ trợ xã hội | STUDENT |
| Nhu cầu phòng dễ tiếp cận | Điều kiện bố trí phòng bắt buộc | STUDENT |
| Phương thức, điểm và thang điểm xét tuyển | Đánh giá tân sinh viên | ACADEMIC_RECORD |
| GPA, CPA | Đánh giá sinh viên đang học | ACADEMIC_RECORD |
| Điểm rèn luyện | Thông tin phục vụ kiểm tra hồ sơ; chưa là mục tiêu độc lập | ACADEMIC_RECORD |

Tân sinh viên không có CPA không đồng nghĩa CPA bằng 0. Sinh viên đang học đăng ký mới cũng không được đánh giá kém chỉ vì chưa có lịch sử ở KTX.

### 2.2. Hồ sơ đăng ký

| Dữ liệu | Ý nghĩa |
|---|---|
| Đợt đăng ký | Xác định năm học, kỳ thuê và phạm vi xét duyệt |
| Loại đăng ký | Mới, gia hạn, chuyển phòng |
| Phòng hiện tại/phòng cũ | Xác định nhu cầu duy trì chỗ ở |
| Ngân sách tối đa | Giới hạn giá thuê có thể chấp nhận |
| Tòa nhà mong muốn | Nguyện vọng vị trí |
| Sức chứa phòng mong muốn | Nguyện vọng loại phòng |
| Mong muốn điều hòa | Nguyện vọng tiện nghi |
| Mong muốn giữ/chấp nhận phòng cũ | Gia hạn: muốn giữ; chuyển phòng: chấp nhận phòng cũ nếu không đổi được |
| Thời điểm nộp | Thông tin quản lý, có thể dùng để sắp xếp danh sách hiển thị |
| Tính hợp lệ | Kết quả kiểm tra điều kiện thuê và hồ sơ |

Nguồn: APPLICATION, REGISTRATION_PERIOD.

### 2.3. Cơ sở vật chất

| Dữ liệu | Ý nghĩa |
|---|---|
| Tòa nhà, khoảng cách đến trường | Mức độ phù hợp về vị trí |
| Sức chứa phòng | Giới hạn số người |
| Số chỗ đã cam kết | Nguồn lực không thể cấp lại |
| Chính sách giới tính | Điều kiện phân bổ |
| Giá thuê tháng/người | Khả năng chi trả |
| Tầng, thang máy, khả năng tiếp cận | Điều kiện hỗ trợ di chuyển |
| Điều hòa | Mức độ đáp ứng tiện nghi |
| Trạng thái hoạt động | Khả năng sử dụng phòng |

Nguồn: BUILDING, ROOM. Số chỗ khả dụng = sức chứa − số chỗ đã cam kết đối với phòng hoạt động; bằng 0 đối với phòng bảo trì.

### 2.4. Tham số chính sách

Khác với biến môi trường, tham số chính sách do người quản lý lựa chọn:

- Sáu trọng số (tổng bằng 1) cho học tập, hỗ trợ kinh tế – xã hội, xa nhà, tân sinh viên, duy trì chỗ ở và mức độ phù hợp phòng. Người quản lý điều chỉnh cả sự đánh đổi giữa xét duyệt và bố trí phòng.
- Tỷ lệ tối thiểu dành cho tân sinh viên và sinh viên khó khăn (tùy chọn).

Các tham số được lưu trong PLAN. Thay đổi chúng không làm thay đổi hồ sơ sinh viên hay thông tin phòng.

## 3. Xây dựng tiêu chí đánh giá

Mọi điểm tiêu chí được chuẩn hóa trong đoạn [0,100]. Quy tắc tính điểm được định nghĩa trong chương trình, không cần bảng tiêu chí riêng.

### 3.1. Thành tích học tập — $A_i$

Đối với tân sinh viên, dùng điểm xét tuyển đầu vào. Đối với sinh viên đang học, dùng CPA hiện tại. Một bảng quy đổi minh họa cho điểm thi thang 30:

| Mức | Điểm đầu vào | CPA thang 4 | Điểm ưu tiên |
|---|---|---|---:|
| Xuất sắc | ≥ 28 | ≥ 3.6 | 100 |
| Giỏi | [26,28) | [3.2,3.6) | 80 |
| Khá | [24,26) | [2.5,3.2) | 60 |
| Trung bình | [21,24) | [2.0,2.5) | 40 |
| Thấp hơn | < 21 | < 2.0 | 20 |

Với nhiều phương thức xét tuyển, cần bảng ngưỡng riêng theo phương thức trong chương trình. Không mặc nhiên coi 90/100 tương đương 27/30 về thành tích. Phiên bản demo có thể giới hạn dữ liệu tân sinh viên vào một phương thức xét tuyển thang 30. Nếu có dữ liệu thứ hạng đầy đủ, percentile theo nhóm tương đương là hướng mở rộng. Hồ sơ thiếu dữ liệu bắt buộc cần được bổ sung trước khi chạy, không gán điểm 0 tùy tiện.

### 3.2. Hỗ trợ kinh tế – xã hội — $H_i$

| Nhóm kinh tế đã xác minh | Điểm |
|---|---:|
| Hộ nghèo | 100 |
| Hộ cận nghèo | 80 |
| Hoàn cảnh khó khăn khác | 50 |
| Bình thường | 0 |

Gọi đây là điểm hỗ trợ kinh tế – xã hội (không phải chỉ đo nghèo). Trong mô hình đơn giản, nếu thuộc diện chính sách ưu tiên thì lấy $H_i=\max(H_i^{economic},80)$. Đây là quy tắc minh họa, nhằm tránh cộng trùng điểm. Nhóm khó khăn dùng cho chỉ tiêu được xác định riêng theo `economic_status` (khác bình thường), không mặc nhiên đồng nhất với mọi diện chính sách.

### 3.3. Khoảng cách địa lý — $D_i$

Gọi $d_i$ là khoảng cách từ nơi thường trú đến trường, tính bằng km:

$$D_i=100\min(d_i/400,1).$$

Điểm tăng theo khoảng cách và đạt tối đa từ 400 km trở lên. Khoảng cách là đại diện gần đúng cho khó khăn đi lại, chưa phản ánh đầy đủ điều kiện giao thông hay chỗ ở thay thế.

### 3.4. Hỗ trợ tân sinh viên — $N_i$

$$N_i=\begin{cases}100 & \text{tân sinh viên}\\0 & \text{sinh viên đang học}\end{cases}$$

Xác định tân sinh viên theo năm nhập học và năm học của đợt đăng ký (giả định năm học đầu tiên là giai đoạn tân sinh viên).

### 3.5. Duy trì chỗ ở — $C_i$

$$C_i=\begin{cases}100 & \text{hồ sơ gia hạn hoặc chuyển phòng hợp lệ}\\0 & \text{đăng ký mới}\end{cases}$$

Tiêu chí này ưu tiên khả năng tiếp tục ở KTX. Nguyện vọng giữ nguyên phòng của hồ sơ gia hạn được tính riêng trong mức phù hợp phòng, tránh nhầm giữa tiếp tục ở KTX và giữ đúng phòng cũ. Với hồ sơ chuyển phòng, ưu tiên đổi phòng; phòng cũ chỉ là lựa chọn dự phòng nếu được chấp nhận.

### 3.6. Mức độ phù hợp sinh viên – phòng — $P_{ij}$

Điểm này phụ thuộc vào cả hồ sơ $i$ và phòng $j$. Chỉ tính trên các cặp đủ điều kiện phân bổ.

| Thành phần | Quy tắc minh họa | Trọng số nội bộ |
|---|---|---:|
| Vị trí | Tòa nhà đúng nguyện vọng: 100; khác: 0. Nếu không có nguyện vọng, dùng $100\max(0,1-d_j/5)$, với $d_j$ tính bằng km | 30% |
| Giá thuê | $100(1-p_j/B_i)$, với $p_j$ là giá thuê tháng và $B_i>0$ là ngân sách tối đa | 30% |
| Loại phòng | Đúng sức chứa mong muốn: 100; khác: 0 | 15% |
| Điều hòa | Đáp ứng mong muốn điều hòa: 100; không đáp ứng: 0 | 10% |
| Nguyện vọng cư trú | Gia hạn có nguyện vọng giữ phòng: phòng cũ 100, khác 0; chuyển phòng: phòng khác 100, phòng cũ dự phòng 0 | 15% |

Bỏ các thành phần nguyện vọng không áp dụng (loại phòng không chọn, điều hòa không yêu cầu, hoặc nguyện vọng cư trú không áp dụng) và chuẩn hóa lại trọng số nội bộ cho từng hồ sơ. Vị trí và giá luôn được tính. Ngân sách phải dương; giá phòng không âm. Các tỷ trọng nội bộ này cố định trong demo. Chênh lệch ngân sách có thể làm thay đổi tập phòng khả thi. Điểm giá phản ánh phần ngân sách còn lại theo tỷ lệ, không phải điểm ưu tiên người nghèo; việc hỗ trợ kinh tế được xử lý bằng $H_i$. Khi trọng số phù hợp phòng lớn hơn 0, $P_{ij}$ có thể tác động cả tới danh sách được nhận và cách bố trí.

Giá thuê không vượt ngân sách và khả năng tiếp cận bắt buộc là ràng buộc cứng, không thể bù trừ bằng điểm tiện nghi cao.

## 4. Mô hình toán học

### 4.1. Tập hợp và tham số

- $I$: tập hồ sơ hợp lệ trong đợt xét duyệt, chỉ số $i$.
- $J$: tập phòng, chỉ số $j$.
- $b_j$: số chỗ khả dụng của phòng $j$.
- $a_{ij}\in\{0,1\}$: bằng 1 nếu hồ sơ $i$ có thể được bố trí vào phòng $j$ (giới tính phù hợp, phòng hoạt động, ngân sách đủ, đáp ứng nhu cầu tiếp cận và quy tắc chuyển phòng); ngược lại bằng 0.
- $A_i,H_i,D_i,N_i,C_i$: điểm ưu tiên sinh viên.
- $P_{ij}$: điểm phù hợp phòng.
- $I_N,I_H$: tập tân sinh viên và tập sinh viên khó khăn.

### 4.2. Biến quyết định

$$x_{ij}=\begin{cases}1 & \text{hồ sơ i được phân bổ vào phòng j}\\0 & \text{ngược lại}\end{cases}$$

$$y_i=\begin{cases}1 & \text{hồ sơ i được cấp chỗ}\\0 & \text{ngược lại}\end{cases}$$

Liên hệ giữa hai biến:

$$y_i=\sum_{j\in J}x_{ij}.$$

Không cần biến sử dụng phòng $z_j$ vì phiên bản này không tối ưu chi phí đóng/mở phòng.

### 4.3. Ràng buộc cứng

Ràng buộc cứng không được vi phạm, bất kể trọng số chính sách.

**R1 — Hồ sơ hợp lệ, đúng đợt và không trùng:** chỉ đưa vào $I$ các hồ sơ đúng đợt, đã xác minh, đủ điều kiện thuê, nộp đúng hạn, không có chỗ đã cam kết cho kỳ mới. Mỗi sinh viên có tối đa một hồ sơ/đợt. Ban quản lý kiểm tra điều kiện gia hạn (ví dụ không thuộc trường hợp bị cấm gia hạn do vi phạm nghiêm trọng); lưu kết luận trong `is_valid`, không xây thêm hệ thống kỷ luật. Hồ sơ không hợp lệ được báo riêng.

**R2 — Một sinh viên tối đa một phòng:**

$$\sum_{j\in J}x_{ij}=y_i\le 1,\quad \forall i\in I.$$

**R3 — Không vượt sức chứa:** gọi $c_j$ là sức chứa thiết kế, $r_j$ là chỗ đã cam kết. Với phòng hoạt động, $b_j=c_j-r_j$, với $0\le r_j\le c_j$; phòng bảo trì có $b_j=0$.

$$\sum_{i\in I}x_{ij}\le b_j,\quad \forall j\in J.$$

**R4 — Phân loại nam/nữ:** gọi $g_i$ là nhóm giới tính của sinh viên, $g_j$ là nhóm được phép ở phòng. Nếu $g_i\ne g_j$ thì $x_{ij}=0$. Nhờ phân loại cố định, không thể xếp nam và nữ chung phòng, kể cả phòng đã có người ở (quản lý xác nhận chỗ cam kết phù hợp phân loại).

**R5 — Trạng thái phòng:** nếu phòng không ACTIVE (đang bảo trì), hoặc không còn chỗ khả dụng, thì $x_{ij}=0$ với mọi hồ sơ.

**R6 — Khả năng chi trả:** nếu giá thuê tháng/người $p_j$ vượt ngân sách tối đa $B_i$ của sinh viên thì $x_{ij}=0$. Không được vượt ngân sách để tăng công suất hoặc điểm học tập.

**R7 — Khả năng tiếp cận:** nếu sinh viên cần phòng dễ tiếp cận nhưng phòng không đáp ứng (`is_accessible=false`), thì $x_{ij}=0$. Cờ này do quản lý xác nhận dựa trên lối đi, tầng, thang máy và điều kiện thực tế; có thang máy không tự động đồng nghĩa phòng phù hợp.

**R8 — Gia hạn và chuyển phòng:**

- Hồ sơ RENEWAL/TRANSFER phải có phòng cũ hợp lệ; hồ sơ NEW không có phòng cũ.
- RENEWAL có thể nhận phòng cũ hoặc phòng khác đủ điều kiện; giữ phòng cũ là nguyện vọng mềm, không phải quyền tự động.
- TRANSFER mặc định phải nhận phòng khác. Nếu sinh viên chấp nhận giữ phòng cũ như phương án dự phòng (`prefer_keep_room=true` đối với TRANSFER), phòng cũ vẫn được đưa vào tập khả thi nếu đáp ứng các điều kiện khác.
- Hồ sơ không được cấp chỗ sẽ vào danh sách chờ; chỉ áp dụng cho người có kỳ thuê cũ đã kết thúc trước kỳ mới. Không dùng mô hình này để hủy quyền thuê còn hiệu lực.

**R9 — Bảo vệ chỗ đã cam kết:** các chỗ ngoài phạm vi xét duyệt được trừ khỏi sức chứa; không phân bổ lại, không trừ thêm chỗ của hồ sơ gia hạn/chuyển phòng đang xét. Phương án nháp không làm thay đổi quỹ chỗ.

**R10 — Miền giá trị:** $x_{ij},y_i\in\{0,1\}$.

Trong triển khai, các điều kiện R4–R8 được tổng hợp thành $a_{ij}$:

$$x_{ij}\le a_{ij},\quad a_{ij}\in\{0,1\}.$$

Chỉ tạo biến gán phòng cho tập cặp khả thi $E=\{(i,j):a_{ij}=1\}$; các cặp khác mặc định bằng 0. R1 và R9 được kiểm tra khi chuẩn bị dữ liệu; R2, R3 và các chỉ tiêu nhóm được áp dụng trực tiếp trong bộ giải.

**Ràng buộc mềm:** đúng tòa nhà, loại phòng, có điều hòa, mức giá thấp hơn ngân sách, giữ phòng cũ khi gia hạn hoặc đổi phòng theo mong muốn. Các yếu tố này không loại cặp sinh viên–phòng nếu không đáp ứng; chúng được phản ánh bằng $P_{ij}$.

### 4.4. Ràng buộc chính sách (tùy chọn)

Tỷ lệ tân sinh viên tối thiểu trong số hồ sơ được cấp chỗ:

$$\sum_{i\in I_N}y_i\ge \alpha\sum_{i\in I}y_i.$$

Tỷ lệ sinh viên khó khăn tối thiểu:

$$\sum_{i\in I_H}y_i\ge \beta\sum_{i\in I}y_i.$$

$\alpha,\beta\in[0,1]$ do quản lý cấu hình, ví dụ 30% và 20%. Hai nhóm có thể giao nhau. Các tỷ lệ này tính trên số sinh viên được cấp chỗ, không phải tổng hồ sơ của từng nhóm.

Trong demo, tỷ lệ bằng 0 khi tắt. Khi bật, đây là cam kết cứng. Giải cấp 1 hai lần trên cùng bộ dữ liệu: lần đầu tắt cả hai chỉ tiêu để lấy $K_0$, lần sau áp dụng tỷ lệ quản lý chọn để lấy $K^*$. Hiển thị cả hai số và số chỗ cấp giảm $K_0-K^*$. Quản lý có thể tạo một phương án mới với tỷ lệ khác.

Ví dụ có 10 hồ sơ tranh 10 chỗ, tất cả đều phù hợp và chỉ 2 người là tân sinh viên. Nếu yêu cầu ít nhất 30% người được cấp là tân sinh viên, cấp 7 chỗ sẽ cần ít nhất 3 tân sinh viên. Cấp 6 chỗ với 2 tân sinh viên đạt yêu cầu. Màn hình hiển thị **10 → 6 chỗ, giảm 4**. Với các ràng buộc hiện tại, cấp 0 chỗ luôn là một nghiệm khả thi. Nếu tối ưu chỉ cấp được 0 chỗ, hệ thống hiển thị kết quả đó và giải thích điều kiện giới hạn.

### 4.5. Hàm mục tiêu

| Mục tiêu | Hàm cần tối đa hóa | Ý nghĩa |
|---|---|---|
| $F_0$ | $\sum_i y_i$ | Số sinh viên được cấp chỗ |
| $F_1$ | $\sum_i A_i y_i$ | Thành tích học tập |
| $F_2$ | $\sum_i H_i y_i$ | Hỗ trợ xã hội |
| $F_3$ | $\sum_i D_i y_i$ | Hỗ trợ sinh viên xa nhà |
| $F_4$ | $\sum_i N_i y_i$ | Hỗ trợ tân sinh viên |
| $F_5$ | $\sum_i C_i y_i$ | Duy trì chỗ ở |
| $F_6$ | $\sum_{i,j:a_{ij}=1} P_{ij}x_{ij}$ | Phù hợp phòng |

Các mục tiêu đều là hàm tuyến tính theo biến quyết định. Các mục tiêu F1–F5 mô tả đặc điểm của nhóm được cấp chỗ; F6 đánh giá chất lượng phân bổ cụ thể. Mục tiêu giữ phòng cũ, giá thuê thấp và đáp ứng tiện nghi được tích hợp trong $F_6$ thay vì mở rộng thêm bảng hoặc biến.

## 5. Phương pháp giải

### 5.1. Tối ưu hai cấp kết hợp tổng trọng số

Dùng quy hoạch tuyến tính nguyên 0–1. Chọn mặc định ưu tiên phục vụ nhiều sinh viên nhất trong phạm vi chính sách đang bật, sau đó cho phép đánh đổi giữa sáu mục tiêu còn lại.

**Cấp 1 — Cấp nhiều chỗ nhất:** tìm $K^*=\max F_0$ dưới tất cả ràng buộc. Nếu $K^*=0$, trả về danh sách chờ và giải thích điều kiện giới hạn.

**Cấp 2 — Tối ưu các mục tiêu quản lý:** cố định $\sum_i y_i=K^*$, cho người quản lý thiết lập sáu trọng số $w_1,\ldots,w_6$ không âm, tổng bằng 1.

Đặt $q_i=w_1A_i+w_2H_i+w_3D_i+w_4N_i+w_5C_i$ và giải:

$$\max Z=\sum_i q_i y_i+w_6\sum_{(i,j)\in E}P_{ij}x_{ij}
=\sum_{(i,j)\in E}(q_i+w_6P_{ij})x_{ij}.$$

Tất cả tiêu chí cá nhân/cặp phòng có thang 0–100, và số người được cấp cố định ở cấp 2. Vì vậy $F_1,\ldots,F_6$ đều có cùng cận tham chiếu $100K^*$; chia cho cận chung không đổi nghiệm. Có thể hiển thị $Z/K^*$ như điểm tổng hợp bình quân, nhưng không dùng nó để so sánh trực tiếp hai bộ trọng số khác nhau.

Khi $w_6>0$, thay đổi mức độ coi trọng phòng phù hợp có thể làm thay đổi cả người được nhận lẫn phòng. Khi $w_6=0$, mức phù hợp không ảnh hưởng đến giá trị tối ưu cấp 2; có thể tối đa hóa $F_6$ làm tiêu chí phụ giữa các nghiệm cùng đạt $Z^*$, nếu còn thời gian giải. Không bắt buộc thực hiện lần lượt từng hồ sơ để phá đồng hạng ở dữ liệu lớn. Nếu vẫn có nhiều nghiệm tối ưu, chấp nhận bất kỳ nghiệm nào; kiểm thử theo giá trị mục tiêu, ràng buộc và chỉ số, không bắt buộc trùng mã phòng.

Nếu cần hiển thị điểm xét duyệt cá nhân trên thang 0–100, dùng $q_i/(1-w_6)$ khi $w_6<1$; nếu $w_6=1$ thì không áp dụng. Điểm này chỉ để giải thích phần xét duyệt, không phải toàn bộ giá trị của cặp sinh viên–phòng.

Chỉ chốt $K^*$ khi cấp 1 được chứng minh tối ưu. Nếu hết thời gian ở cấp 1, trả nghiệm khả thi hiện có và ghi rõ chưa chứng minh tối đa số chỗ; không gọi cấp 2 là tối ưu toàn bài toán. Nếu hết thời gian ở cấp 2, trả nghiệm khả thi tốt nhất đã tìm được với số chỗ $K^*$ và ghi rõ chất lượng mục tiêu chưa được chứng minh tối ưu. Nếu dùng CP-SAT, quy đổi điểm/trọng số thành hệ số nguyên nhất quán; kiểm thử và báo cáo theo độ chính xác đã chọn.

### 5.2. Lý do lựa chọn phương pháp

- Tổng trọng số dễ giải thích cho người quản lý và cho phép thay đổi chính sách trực tiếp.
- ILP xử lý đồng thời giới hạn sức chứa, điều kiện phòng và chỉ tiêu nhóm; không chỉ xếp hạng sinh viên rồi gán phòng một cách tham lam.
- AHP có thể dùng để xác định trọng số nếu cần nhưng không bắt buộc. TOPSIS/SAW đơn thuần không giải quyết trọn vẹn bài toán phân bổ có ràng buộc.
- Có thể dùng bộ giải MILP hoặc CP-SAT với hệ số được chuyển sang số nguyên. Nếu có giới hạn thời gian giải, phải phân biệt nghiệm tối ưu đã được chứng minh và nghiệm khả thi chưa chứng minh tối ưu. Tổng trọng số không bảo đảm tìm được mọi nghiệm Pareto của bài toán nguyên.

### 5.3. Quy trình xử lý

1. Đọc dữ liệu đợt đăng ký, sinh viên và phòng từ CSDL.
2. Kiểm tra tính hợp lệ, các trường bắt buộc và số chỗ khả dụng.
3. Tính điểm $A_i,H_i,D_i,N_i,C_i$; tạo ma trận khả thi $a_{ij}$ và điểm $P_{ij}$.
4. Quản lý chọn trọng số và chỉ tiêu chính sách.
5. Xây dựng mô hình, giải hai cấp theo mục 5.1.
6. Sinh danh sách phân bổ và danh sách chờ.
7. Lưu PLAN và ASSIGNMENT; tính chỉ số so sánh.
8. Quản lý lựa chọn phương án và phê duyệt. Khi phê duyệt phải kiểm tra dữ liệu nguồn lực còn phù hợp.

Với dữ liệu nhỏ của mock demo, có thể liệt kê các phân bổ khả thi rồi chọn theo đúng thứ tự ở mục 5.1. Cách này cũng cho kết quả tham chiếu để kiểm tra bộ giải.

## 6. Cơ sở dữ liệu quan hệ rút gọn

### 6.1. Nguyên tắc thiết kế

CSDL gồm 8 bảng: 6 bảng dữ liệu nghiệp vụ và 2 bảng lưu phương án. Biến quyết định $x_{ij},y_i$ được tạo trong bộ giải, không lưu toàn bộ ma trận vào CSDL. Hàm mục tiêu, ràng buộc và quy tắc tính điểm nằm trong chương trình. PLAN lưu tham số chính sách; ASSIGNMENT lưu kết quả.

Ký hiệu: PK = khóa chính; FK = khóa ngoại; UQ = duy nhất; NULL = có thể thiếu hoặc không áp dụng. Các trường không ghi NULL mặc định là bắt buộc, trừ các trường kết quả chưa được tính khi phương án đang chạy.

### 6.2. STUDENT — Sinh viên

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| student_id | VARCHAR, PK | Mã sinh viên |
| full_name | VARCHAR | Họ tên |
| gender | ENUM | MALE, FEMALE (nhóm phân phòng trong demo) |
| enrollment_year | INT | Năm nhập học |
| major | VARCHAR | Ngành học |
| hometown | VARCHAR | Quê quán |
| distance_km | DECIMAL | Khoảng cách đến trường |
| economic_status | ENUM | NORMAL, HARDSHIP, NEAR_POOR, POOR |
| policy_priority | BOOLEAN | Thuộc diện chính sách ưu tiên |
| needs_accessible_room | BOOLEAN | Cần phòng dễ tiếp cận |

Kiểm tra khoảng cách không âm, năm nhập học không sau năm học đang xét và nhóm giới tính thuộc miền giá trị demo.

### 6.3. ACADEMIC_RECORD — Kết quả học tập hiện tại

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| student_id | VARCHAR, PK, FK → STUDENT | Mã sinh viên |
| admission_method | VARCHAR | Phương thức xét tuyển |
| admission_score | DECIMAL | Điểm xét tuyển |
| admission_max_score | DECIMAL | Thang điểm |
| gpa | DECIMAL, NULL | GPA học kỳ gần nhất |
| cpa | DECIMAL, NULL | CPA tích lũy |
| conduct_score | INT, NULL | Điểm rèn luyện |

Quan hệ 1–0..1 với STUDENT; hồ sơ hợp lệ phải có bản ghi học tập tương ứng. Không lưu lịch sử học kỳ. GPA/CPA có thể NULL đối với tân sinh viên, CPA bắt buộc đối với sinh viên đang học trong demo. Điểm đầu vào nằm trong [0, admission_max_score], thang điểm dương, CPA/GPA nếu có nằm trong [0,4].

### 6.4. BUILDING — Tòa nhà

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| building_id | INT, PK | Mã tòa nhà |
| building_name | VARCHAR | Tên tòa nhà |
| distance_to_campus | DECIMAL | Khoảng cách đến trường (km) |
| has_elevator | BOOLEAN | Có thang máy |

### 6.5. ROOM — Phòng

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| room_id | INT, PK | Mã phòng |
| building_id | INT, FK → BUILDING | Tòa nhà |
| room_number | VARCHAR | Số phòng |
| capacity | INT | Sức chứa thiết kế |
| reserved_slots | INT | Chỗ đã cam kết ngoài đợt xét duyệt, mặc định 0 |
| gender_type | ENUM | MALE, FEMALE; phải trùng nhóm của sinh viên |
| monthly_price | DECIMAL | Giá thuê tháng/người |
| floor | INT | Tầng |
| has_air_conditioner | BOOLEAN | Có điều hòa |
| is_accessible | BOOLEAN | Phòng đáp ứng điều kiện tiếp cận |
| status | ENUM | ACTIVE, MAINTENANCE |

UQ(building_id, room_number); CHECK(capacity > 0); CHECK(0 ≤ reserved_slots ≤ capacity); CHECK(monthly_price ≥ 0). `reserved_slots` là số liệu hiện trạng do quản lý nhập cho đợt đang xét, không phải bảng quản lý hợp đồng hay số chỗ trống tự động cập nhật theo mỗi phương án thử nghiệm.

### 6.6. REGISTRATION_PERIOD — Đợt đăng ký

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| period_id | INT, PK | Mã đợt |
| academic_year | VARCHAR | Năm học, ví dụ 2026–2027 |
| semester | INT | Học kỳ mở đợt (demo: 1, đầu năm học) |
| registration_start | DATE | Bắt đầu đăng ký |
| registration_end | DATE | Kết thúc đăng ký |
| stay_start | DATE | Bắt đầu thuê |
| stay_end | DATE | Kết thúc thuê |

Kiểm tra `registration_start ≤ registration_end < stay_start < stay_end`; năm học xác định năm nhập học của nhóm tân sinh viên. Các mốc thuê áp dụng chung cho cả đợt.

### 6.7. APPLICATION — Hồ sơ đăng ký

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| application_id | INT, PK | Mã hồ sơ |
| student_id | VARCHAR, FK → STUDENT | Sinh viên |
| period_id | INT, FK → REGISTRATION_PERIOD | Đợt đăng ký |
| application_type | ENUM | NEW, RENEWAL, TRANSFER |
| current_room_id | INT, FK → ROOM, NULL | Phòng hiện tại/phòng cũ |
| max_budget | DECIMAL | Ngân sách thuê tháng tối đa |
| preferred_building_id | INT, FK → BUILDING, NULL | Tòa nhà mong muốn |
| preferred_capacity | INT, NULL | Sức chứa mong muốn |
| prefer_air_conditioner | BOOLEAN | Có mong muốn điều hòa |
| prefer_keep_room | BOOLEAN | RENEWAL: muốn giữ phòng; TRANSFER: chấp nhận phòng cũ dự phòng; NEW: false |
| submitted_at | TIMESTAMP | Thời điểm nộp |
| is_valid | BOOLEAN | Hồ sơ đã xác minh và hợp lệ |

UQ(student_id, period_id); CHECK(max_budget > 0). Hồ sơ gia hạn/chuyển phòng cần có phòng cũ; NEW có current_room_id = NULL và prefer_keep_room = false. TRANSFER chỉ được chọn phòng cũ khi prefer_keep_room = true. Kiểm tra ngày nộp thuộc đợt và nhóm giới tính của phòng cũ nếu có. `false` đối với mong muốn điều hòa nghĩa là không yêu cầu, không phải bắt buộc phòng không có điều hòa.

### 6.8. PLAN — Phương án quyết định

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| plan_id | INT, PK | Mã phương án |
| period_id | INT, FK → REGISTRATION_PERIOD | Đợt xét duyệt |
| plan_name | VARCHAR | Tên chính sách/phương án |
| academic_weight | DECIMAL | $w_1$ |
| hardship_weight | DECIMAL | $w_2$ |
| distance_weight | DECIMAL | $w_3$ |
| freshman_weight | DECIMAL | $w_4$ |
| renewal_weight | DECIMAL | $w_5$ |
| suitability_weight | DECIMAL | $w_6$ |
| min_freshman_ratio | DECIMAL | $\alpha$, mặc định 0 |
| min_hardship_ratio | DECIMAL | $\beta$, mặc định 0 |
| objective_value | DECIMAL, NULL | Giá trị $Z$ của phương án, theo trọng số của PLAN |
| solver_status | ENUM | OPTIMAL, FEASIBLE, INFEASIBLE, UNKNOWN |
| created_at | TIMESTAMP | Thời điểm tạo |
| status | ENUM | DRAFT, APPROVED, SUPERSEDED |

Mọi trọng số không âm, tổng bằng 1; tỷ lệ nằm trong [0,1]. Mỗi đợt tối đa một phương án APPROVED tại một thời điểm. Không phê duyệt nghiệm không khả thi hoặc chưa có nghiệm. Nếu nghiệm chỉ FEASIBLE, người quản lý phải thấy rõ trạng thái này trước khi phê duyệt. Không cần bảng riêng cho CRITERION, SCENARIO hay trọng số vì bộ tiêu chí cố định.

### 6.9. ASSIGNMENT — Kết quả quyết định

| Thuộc tính | Kiểu | Ý nghĩa |
|---|---|---|
| plan_id | INT, PK, FK → PLAN | Phương án |
| application_id | INT, PK, FK → APPLICATION | Hồ sơ |
| room_id | INT, FK → ROOM, NULL | Phòng được cấp |
| priority_score | DECIMAL, NULL | Điểm xét duyệt $q_i/(1-w_6)$ trên thang 0–100; NULL nếu $w_6=1$ |
| suitability_score | DECIMAL, NULL | Điểm $P_{ij}$ nếu được cấp chỗ |

PK(plan_id, application_id). Với mỗi phương án có nghiệm, lưu một bản ghi cho mỗi hồ sơ hợp lệ được xét. `room_id = NULL` nghĩa là chưa được cấp chỗ (danh sách chờ), không phải hồ sơ không hợp lệ. Hồ sơ và phương án phải thuộc cùng một đợt. Chỉ phương án APPROVED là kết quả phân bổ chính thức; các bản ghi nháp không chiếm chỗ thực tế.

Điểm ưu tiên cá nhân là cách hiển thị phần xét duyệt của mục tiêu cấp 2, không bao gồm điểm phù hợp phòng. Để giải thích kết quả từng hồ sơ, cần xét thêm sức chứa, các phòng khả thi và chỉ tiêu nhóm.

### 6.10. Sơ đồ ERD

```mermaid
erDiagram
    STUDENT ||--o| ACADEMIC_RECORD : has
    STUDENT ||--o{ APPLICATION : submits
    REGISTRATION_PERIOD ||--o{ APPLICATION : receives
    BUILDING ||--o{ ROOM : contains
    BUILDING o|--o{ APPLICATION : preferred_building
    ROOM o|--o{ APPLICATION : current_room
    REGISTRATION_PERIOD ||--o{ PLAN : includes
    PLAN ||--o{ ASSIGNMENT : contains
    APPLICATION ||--o{ ASSIGNMENT : evaluated_in
    ROOM o|--o{ ASSIGNMENT : allocated_room
```

### 6.11. Ánh xạ CSDL sang mô hình toán học

| Thành phần | Nguồn |
|---|---|
| $I$ | APPLICATION hợp lệ, JOIN STUDENT và ACADEMIC_RECORD |
| $J,b_j$ | ROOM |
| $a_{ij}$ | STUDENT, APPLICATION, ROOM |
| $A_i$ | ACADEMIC_RECORD, STUDENT, REGISTRATION_PERIOD |
| $H_i,D_i$ | STUDENT |
| $N_i$ | STUDENT, REGISTRATION_PERIOD |
| $C_i$ | APPLICATION |
| $P_{ij}$ | APPLICATION, ROOM, BUILDING |
| $w_k,\alpha,\beta$ | PLAN |
| $x_{ij},y_i$ | Khởi tạo trong bộ giải |
| Kết quả nghiệm | ASSIGNMENT |

## 7. Hệ trợ giúp quyết định và tương tác người dùng

### 7.1. Các kịch bản chính sách

| Tiêu chí | Ưu tiên học tập | Hỗ trợ xã hội | Tân sinh viên | Ổn định | Cân bằng | Phù hợp phòng |
|---|---:|---:|---:|---:|---:|---:|
| Học tập | 50% | 10% | 10% | 10% | 15% | 10% |
| Hỗ trợ kinh tế – xã hội | 10% | 50% | 15% | 10% | 20% | 10% |
| Xa nhà | 10% | 15% | 10% | 10% | 15% | 10% |
| Tân sinh viên | 10% | 5% | 45% | 5% | 15% | 10% |
| Duy trì chỗ ở | 10% | 5% | 5% | 50% | 15% | 10% |
| Phù hợp phòng | 10% | 15% | 15% | 15% | 20% | 50% |

Mỗi cột có tổng 100%. Các bộ trọng số là mẫu để bắt đầu, không phải chính sách bắt buộc. Người quản lý có thể chọn hoặc sửa cả sáu trọng số, bật/tắt hai chỉ tiêu nhóm, chạy lại mô hình và lưu nhiều phương án.

Khi so sánh các chính sách, giữ nguyên dữ liệu và chỉ tiêu nếu mục đích là phân tích tác động của trọng số; nếu thay đổi chỉ tiêu, ghi rõ thay đổi đó. Không đảm bảo mọi lần chỉnh trọng số đều làm đổi danh sách: các chính sách có thể cùng chọn một nghiệm, hoặc ràng buộc cứng có thể giới hạn lựa chọn.

### 7.2. Ví dụ nhỏ để kiểm chứng thuật toán (không phải quy mô bài toán)

Để kiểm chứng riêng tác động của điểm xét duyệt, dùng hai bộ trọng số thử nghiệm với $w_6=0$, không dùng các preset đầy đủ ở mục 7.1. Bộ học tập là (60%, 10%, 10%, 10%, 10%, 0%); bộ xã hội là (10%, 60%, 15%, 10%, 5%, 0%). Nếu đồng hạng về $Z$, tối đa hóa $F_6$ như tiêu chí phụ.

Giả sử có 6 hồ sơ nam hợp lệ, hai phòng nam R1 và R2, mỗi phòng còn hai chỗ. Tất cả đều đủ điều kiện vào cả hai phòng; không áp dụng chỉ tiêu tỷ lệ. Điểm đầu vào đã chuẩn hóa như sau (dữ liệu giả định):

| Hồ sơ | Loại | A | H | D | N | C | P(R1) | P(R2) |
|---|---|---:|---:|---:|---:|---:|---:|---:|
| S1 | Tân SV | 100 | 0 | 80 | 100 | 0 | 90 | 60 |
| S2 | Đang học, mới | 60 | 100 | 90 | 0 | 0 | 80 | 60 |
| S3 | Tân SV | 80 | 80 | 100 | 100 | 0 | 90 | 70 |
| S4 | Đang học, mới | 100 | 0 | 30 | 0 | 0 | 60 | 90 |
| S5 | Gia hạn | 80 | 50 | 60 | 0 | 100 | 60 | 90 |
| S6 | Tân SV | 80 | 0 | 20 | 100 | 0 | 60 | 90 |

Trong bộ mẫu, S2, S3 và S5 thuộc nhóm khó khăn theo tình trạng kinh tế. S1–S6 lần lượt có mã hồ sơ 1–6. Điểm phù hợp phòng trong bảng là đầu vào giả lập sau bước chấm điểm. Để đối chiếu, liệt kê 15 cách chọn bốn người và sáu cách chọn hai trong bốn người cho R1. Cả 90 cách đều khả thi.

| Chỉ số | Ưu tiên học tập | Hỗ trợ xã hội |
|---|---|---|
| Điểm xét duyệt từng hồ sơ (S1 → S6) | 78 / 55 / 76 / 63 / 69 / 60 | 32 / 79,5 / 81 / 14,5 / 52 / 21 |
| Phòng R1 | S1, S3 | S1, S2 |
| Phòng R2 | S4, S5 | S3, S5 |
| Danh sách chờ | S2, S6 | S4, S6 |
| Số SV được cấp chỗ | 4 | 4 |
| Điểm học tập trung bình | 90 | 80 |
| Số SV khó khăn | 2 | 3 |
| Số tân SV / số SV gia hạn | 2 / 1 | 2 / 1 |
| Giá trị $Z$ theo trọng số từng chính sách ($w_6=0$) | 286 | 244,5 |
| Điểm phù hợp phòng trung bình | 90 | 82,5 |

Khi chuyển sang hỗ trợ xã hội, S2 được nhận và S4 vào danh sách chờ. Cả hai đều ở được hai phòng. Điều tạo ra thay đổi là điểm xét duyệt của S2 tăng từ 55 lên 79,5 còn S4 giảm từ 63 xuống 14,5. Ban quản lý nhìn vào số sinh viên khó khăn tăng một và điểm học tập trung bình giảm mười để cân nhắc. Mỗi giá trị $Z$ dùng bộ trọng số riêng, không dùng để kết luận phương án nào tốt hơn về mọi mặt.

Ở chính sách xã hội, đổi phòng cho S2 và S3 cũng cho tổng điểm phù hợp 330. S1 ở R1 trong cả hai phương án. Bảng trên là một kết quả tối ưu tham chiếu; phương án hoán đổi S2 và S3 cũng đúng. Kiểm tra danh sách, sức chứa và tổng điểm thay vì đòi hỏi cùng mã phòng khi đồng hạng.

### 7.3. Các chỉ số so sánh phương án

Tính trực tiếp từ ASSIGNMENT kết hợp dữ liệu nghiệp vụ, không cần bảng chỉ số riêng:

| Chỉ số | Công thức/ý nghĩa |
|---|---|
| Số người được cấp chỗ | Số hồ sơ có room_id khác NULL |
| Tỷ lệ sử dụng chỗ khả dụng | Số chỗ mới cấp / tổng chỗ khả dụng |
| Tỷ lệ đáp ứng nhu cầu | Số hồ sơ được cấp chỗ / số hồ sơ hợp lệ |
| Điểm học tập trung bình | Tổng A của nhóm được cấp / số người được cấp |
| Tỷ lệ hỗ trợ nhóm khó khăn | Số hồ sơ khó khăn được cấp / số hồ sơ khó khăn hợp lệ |
| Tỷ lệ hỗ trợ tân sinh viên | Số tân sinh viên được cấp / số tân sinh viên đăng ký hợp lệ |
| Tỷ lệ đáp ứng sinh viên đang học đăng ký mới | Số hồ sơ NEW của sinh viên đang học được cấp / tổng hồ sơ NEW hợp lệ của sinh viên đang học |
| Tỷ lệ đáp ứng gia hạn | Số hồ sơ gia hạn được cấp / số hồ sơ gia hạn hợp lệ |
| Tỷ lệ giữ phòng cũ | Số hồ sơ RENEWAL có nguyện vọng giữ phòng và được giữ đúng phòng / số hồ sơ RENEWAL được cấp có nguyện vọng giữ phòng |
| Tỷ lệ đáp ứng chuyển phòng | Số hồ sơ TRANSFER được cấp / tổng hồ sơ TRANSFER hợp lệ; thống kê riêng số được chuyển sang phòng khác |
| Đáp ứng theo giới tính | Số hồ sơ được cấp theo nhóm nam/nữ / số hồ sơ hợp lệ của nhóm tương ứng |
| Giá thuê trung bình | Tổng giá thuê tháng của người được cấp / số người được cấp |
| Hồ sơ đổi trạng thái | Số hồ sơ từ được cấp sang chờ và từ chờ sang được cấp giữa hai phương án |
| Hồ sơ không có phòng phù hợp | Số hồ sơ hợp lệ không có cặp nào trong E; có thể phân tích theo nguyên nhân |
| Điểm phù hợp phòng trung bình | Tổng P của các phân bổ / số người được cấp |

Nếu mẫu số bằng 0, hiển thị không áp dụng thay vì 0% gây hiểu nhầm.

### 7.4. Phân tích What-if và độ nhạy

- Tăng dần trọng số hoàn cảnh khó khăn và giảm trọng số học tập tương ứng: theo dõi sự thay đổi số sinh viên mỗi nhóm được hỗ trợ.
- Tăng trọng số phù hợp phòng, giảm tương ứng các trọng số xét duyệt: so sánh nguyện vọng được đáp ứng và các hồ sơ đổi trạng thái.
- Tăng chỉ tiêu tân sinh viên: đánh giá ảnh hưởng đến công suất và các nhóm khác.
- Giảm số phòng hoạt động hoặc tăng số chỗ đã cam kết: đánh giá ảnh hưởng của thiếu nguồn lực.
- Tăng giá thuê: đánh giá số hồ sơ còn có phòng phù hợp ngân sách.

Các thí nghiệm thay đổi nguồn lực được thực hiện trên dữ liệu mô phỏng trong bộ nhớ hoặc bản sao dữ liệu, không tự ý sửa dữ liệu chính thức. So sánh chính sách nên dùng cùng dữ liệu đầu vào.

### 7.5. Giải thích và phê duyệt

Với từng hồ sơ, hiển thị điểm từng tiêu chí, đóng góp theo trọng số, phòng được cấp (nếu có), mức độ đáp ứng nguyện vọng và các điều kiện phòng. Với hồ sơ chưa được cấp chỗ, phân biệt trường hợp không có phòng phù hợp với trường hợp cạnh tranh nguồn lực. Không kết luận một sinh viên bị loại chỉ vì điểm thấp nếu chưa kiểm tra tác động của ràng buộc; nếu muốn phân tích sâu hơn, có thể chạy lại mô hình với điều kiện bắt buộc cấp chỗ cho hồ sơ đó (tính năng mở rộng, không bắt buộc).

Quản lý so sánh phương án theo chỉ số nghiệp vụ, chọn phương án phù hợp và phê duyệt. Chỉ phương án được phê duyệt có hiệu lực chính thức. Dữ liệu hoàn cảnh cá nhân cần được giới hạn quyền truy cập; khi công bố danh sách không công khai chi tiết hoàn cảnh hoặc nhu cầu hỗ trợ của sinh viên.

## 8. Yêu cầu chức năng và kiểm thử

| Chức năng | Tiêu chí nghiệm thu |
|---|---|
| Quản lý dữ liệu đầu vào | Nhập/sửa dữ liệu sinh viên, học tập, phòng và hồ sơ đúng ràng buộc quan hệ |
| Thiết lập chính sách | Chọn hoặc chỉnh sáu trọng số, kiểm tra tổng bằng 1, chỉnh hai chỉ tiêu tùy chọn |
| Sinh phương án | Đáp ứng toàn bộ R1–R10, kiểm tra lại độc lập sau khi giải |
| So sánh phương án | Hai bộ trọng số có thể tạo hai danh sách khác nhau trên cùng dữ liệu |
| Kiểm tra chính sách | Báo số chỗ giảm do chỉ tiêu, kể cả khi tối ưu chỉ cấp 0 chỗ |
| Lưu phương án | Nhiều PLAN cùng đợt, ASSIGNMENT riêng biệt; phương án nháp không chiếm chỗ |
| Phê duyệt | Tối đa một phương án chính thức mỗi đợt |
| Phân tích What-if | Chạy lại trên tham số thay đổi và hiển thị chênh lệch chỉ số |

Các ca kiểm thử quan trọng được liệt kê cụ thể ở mục 10.2. Báo cáo thực nghiệm cần phân biệt dữ liệu giả định, kết quả tham chiếu tính bằng tay và kết quả thực tế của bộ giải.

## 9. Giới hạn thiết kế và kết luận

Thiết kế 8 bảng ưu tiên tính đơn giản cho project môn học. So với hệ quản lý KTX đầy đủ, nó không lưu lịch sử hoàn cảnh, học tập, hợp đồng, phiên bản quy tắc chấm điểm hay snapshot nguồn lực của từng lần giải. Do đó, phương án cũ lưu được danh sách phân bổ nhưng các chỉ số tính lại từ dữ liệu hiện tại có thể thay đổi; không bảo đảm tái lập chính xác quyết định lịch sử. Trong một buổi so sánh, cần giữ nguyên dữ liệu đầu vào. Nếu triển khai thực tế, bổ sung quản lý hợp đồng và snapshot là cần thiết.

Các mục tiêu tài chính, bạn cùng phòng và quản lý thuê theo ngày được loại khỏi mô hình vì không có dữ liệu tương ứng.

Tóm lại, đây là hệ trợ giúp quyết định đa mục tiêu phục vụ nhà trường trong việc trả lời: **Nên cấp chỗ ở cho ai, bố trí vào phòng nào và kết quả sẽ thay đổi ra sao khi chính sách ưu tiên thay đổi?** CSDL quan hệ mô tả môi trường và lưu phương án; mô hình toán học thực hiện tối ưu; người quản lý giữ quyền quyết định cuối cùng.

## 10. Kế hoạch thực nghiệm, báo cáo và dựng mock

### 10.1. Dàn ý báo cáo

| Chương | Nội dung |
|---|---|
| 1. Bài toán quyết định | Đợt phân bổ đầu năm học, các nhóm sinh viên, nguồn cung, chủ thể ra quyết định và những mục tiêu xung đột (mục 1). |
| 2. Dữ liệu và tiêu chí | Biến môi trường, tham số chính sách, đặc trưng học tập của tân sinh viên và sinh viên đang học, cách chấm điểm (mục 2–3). |
| 3. Mô hình toán và cách giải | Biến quyết định, ràng buộc cứng/mềm/chính sách, sáu mục tiêu có trọng số, tối ưu hai cấp (mục 4–5). |
| 4. CSDL và hệ trợ giúp quyết định | Tám bảng, ERD, ánh xạ CSDL sang mô hình, quy trình tạo và so sánh phương án (mục 6–7). |
| 5. Thực nghiệm và kết luận | Kiểm thử nhỏ; chạy bộ dữ liệu đầu năm học; so sánh chính sách, phân tích What-if và giới hạn (mục 8–10). |

Mở báo cáo bằng bối cảnh toàn trường ở mục 1, không mở bằng ví dụ sáu hồ sơ. Ví dụ nhỏ chỉ dùng minh họa và kiểm chứng mô hình.

### 10.2. Kiểm thử nhỏ có kết quả mong đợi

Mỗi ca là một đợt độc lập. Khi so sánh phương án trong một ca, giữ nguyên dữ liệu. Tắt chỉ tiêu nhóm nếu không nêu khác.

| Ca | Dữ liệu và thao tác | Kết quả mong đợi |
|---|---|---|
| A. Đổi chính sách | Bảng S1–S6 và hai bộ trọng số thử nghiệm ở mục 7.2 | Cấp 4/6 ở cả hai; S2 được nhận thêm, S4 chuyển sang chờ. Điểm phù hợp có thể đồng hạng. |
| B. Tranh phòng rẻ | Hai phòng cùng giới tính, giá 500 và 800 nghìn, mỗi phòng còn 1 chỗ. A có ngân sách 800 nghìn, B có ngân sách 500 nghìn. | A vào phòng 800 nghìn, B vào phòng 500 nghìn, cấp đủ 2 chỗ. |
| C. Chỉ tiêu nhóm | 10 hồ sơ và 10 chỗ đều phù hợp, chỉ 2 tân sinh viên; tăng tỷ lệ tối thiểu từ 0 lên 30%. | Số chỗ cấp giảm từ 10 xuống 6; 4 chỗ bỏ trống do chỉ tiêu. |
| D. Giới tính và cung cầu | 4 hồ sơ nam, 2 hồ sơ nữ, 2 chỗ nam và 4 chỗ nữ; tất cả điều kiện khác đều phù hợp. | Chỉ cấp 4/6; 2 nam phải chờ dù còn 2 chỗ nữ. |
| E. Bảo trì và chỗ cam kết | Một phòng nam sức chứa 4, đã cam kết 3; phòng nam khác bảo trì. 3 hồ sơ nam hợp lệ. | Chỉ cấp 1; không cấp vào phòng bảo trì hoặc chỗ đã cam kết. |
| F. Tiếp cận | Hai phòng cùng giới tính, mỗi phòng còn 1 chỗ, chỉ một phòng dễ tiếp cận. A cần hỗ trợ tiếp cận, B không cần. | A vào phòng dễ tiếp cận, B vào phòng còn lại; cấp cả hai. |
| G. Chuyển phòng | Hồ sơ TRANSFER chỉ có phòng cũ đủ điều kiện, kỳ thuê trước đã kết thúc. | Nếu không chấp nhận giữ phòng cũ: chờ; nếu chấp nhận: có thể nhận phòng cũ (và được nhận nếu không có cạnh tranh). |
| H. Hồ sơ và học tập | Tân sinh viên có điểm tuyển sinh nhưng CPA NULL; một hồ sơ không hợp lệ; một hồ sơ hợp lệ không có phòng nào trong ngân sách. | Tân sinh viên được tính điểm từ tuyển sinh; hồ sơ không hợp lệ bị loại trước khi giải; hồ sơ không có phòng vào danh sách chờ. |
| I. Không có nguồn lực | Tất cả phòng đầy hoặc bảo trì. | Cấp 0, danh sách chờ toàn bộ hồ sơ hợp lệ; chỉ số có mẫu số 0 hiển thị không áp dụng. |
| J. Trọng số phù hợp phòng | Hai hồ sơ cạnh tranh 1 chỗ, cùng điều kiện cứng. A có điểm học tập 100, điểm phù hợp 20; B có điểm học tập 60, điểm phù hợp 90. Các mục tiêu khác có trọng số 0. | Khi học tập/phù hợp = 80%/20%, A đạt 84 so với 66 của B; khi = 20%/80%, B đạt 84 so với 36 của A. Danh sách thay đổi nhưng vẫn cấp 1 chỗ. |
| K. Chỉ tiêu giao nhau | 4 hồ sơ, 2 chỗ đều phù hợp. A vừa là tân sinh viên vừa khó khăn, B và C không thuộc hai nhóm, D chỉ là tân sinh viên. Yêu cầu mỗi nhóm tối thiểu 50% số được cấp. | Cấp 2 chỗ và phải có A. Một người có thể đồng thời đóng góp vào cả hai chỉ tiêu. |

Các ca sử dụng dữ liệu giả định, thiết lập các thuộc tính không được nêu sao cho đủ điều kiện. Điểm phù hợp ở ca J là dữ liệu đã chuẩn hóa dùng riêng để kiểm thử mô hình tối ưu.

### 10.3. Thực nghiệm chính: phân bổ đầu năm học

Không cần dữ liệu thật của trường. Sinh dữ liệu giả lập có seed cố định, bảo đảm điểm học tập, hoàn cảnh, giới tính, ngân sách, loại đăng ký và phòng nhất quán với nhau. Có thể chọn quy mô sau:

| Bộ dữ liệu | Hồ sơ | Phòng | Mục đích |
|---|---:|---:|---|
| Nhỏ | 6–20 | 2–5 | Đối chiếu bằng tay và kiểm thử ràng buộc |
| Demo chính | 1.200 | 160 | Phân bổ đầu năm học theo bối cảnh mục 1.1 |
| Mở rộng (không bắt buộc) | 8.000 | 1.000 | Khảo sát khả năng mở rộng nếu còn thời gian |

Bộ demo chính có 500 tân sinh viên NEW, 300 sinh viên đang học NEW, 350 RENEWAL và 50 TRANSFER. Tạo 40 phòng 4 người, 80 phòng 6 người và 40 phòng 8 người (tổng 960 chỗ); 10 phòng loại 6 người bảo trì, 100 chỗ đã cam kết phân bố trên các phòng hoạt động; còn 800 chỗ có thể phân bổ. Nếu thay đổi cơ cấu phòng phải tính lại tổng chỗ.

Gợi ý làm dữ liệu đa dạng (không phải phân bố thực tế của trường):

- Cả nam và nữ; phòng nam/nữ có thể không cân bằng với nhu cầu.
- Sinh viên thuộc nhiều nhóm kinh tế, ở nhiều khoảng cách, có mức học tập khác nhau.
- Phòng có nhiều mức giá thuê, vị trí, tiện nghi và khả năng tiếp cận; một số hồ sơ có ngân sách thấp hơn mọi phòng cùng giới tính.
- Hồ sơ gia hạn/chuyển phòng có phòng cũ hợp lệ, không tính họ vào chỗ đã cam kết; không tạo nhiều sinh viên có cùng phòng cũ vượt sức chứa của phòng đó.
- Tân sinh viên có điểm tuyển sinh hợp lệ, CPA NULL; sinh viên đang học có CPA hợp lệ.

Chạy ít nhất ba chính sách: học tập, hỗ trợ xã hội, cân bằng; nếu thuận tiện, thêm chính sách tân sinh viên, ổn định và phù hợp phòng. Dùng cùng dữ liệu và chỉ tiêu trong lần so sánh trọng số. Sau đó thử ít nhất một tình huống What-if về chỉ tiêu hoặc quỹ phòng.

Bảng kết quả cần điền bằng số liệu **thực chạy**, không điền số giả định như kết quả thực nghiệm:

| Chỉ số | Học tập | Xã hội | Cân bằng |
|---|---|---|---|
| Số hồ sơ được cấp / số hợp lệ | — | — | — |
| Tỷ lệ sử dụng chỗ khả dụng | — | — | — |
| Điểm học tập trung bình | — | — | — |
| Số và tỷ lệ sinh viên khó khăn được cấp | — | — | — |
| Số và tỷ lệ tân sinh viên được cấp | — | — | — |
| Tỷ lệ gia hạn được đáp ứng | — | — | — |
| Điểm phù hợp phòng trung bình | — | — | — |
| Số hồ sơ đổi trạng thái so với cân bằng | — | — | — |
| Thời gian giải và trạng thái bộ giải | — | — | — |

Khi báo cáo, giải thích ít nhất một sự đánh đổi theo nhóm sinh viên và một trường hợp gán phòng do ràng buộc. Nếu các chính sách cho kết quả giống nhau, giải thích nguyên nhân thay vì thay đổi số liệu để tạo khác biệt.

Ở bộ 1.200 × 160, có tối đa 192.000 cặp trước lọc; chỉ tạo biến cho cặp khả thi. Đặt giới hạn thời gian giải phù hợp với máy và hiển thị trạng thái OPTIMAL/FEASIBLE/UNKNOWN. Không yêu cầu chứng minh tối ưu ở bộ mở rộng để hoàn thành bài tập lớn.

### 10.4. Giao diện và kịch bản demo

| Màn hình | Nội dung |
|---|---|
| Tổng quan đầu năm học | Số hồ sơ từng nhóm, quỹ phòng theo giới tính, chỗ cam kết, bảo trì, mức thiếu hụt |
| Sinh viên và phòng | Bảng dữ liệu, lọc nhóm sinh viên, giá phòng, khả năng tiếp cận; mở chi tiết hồ sơ |
| Thiết lập chính sách | Sáu thanh trọng số, hai chỉ tiêu tùy chọn, nút chạy tối ưu |
| Kết quả | Danh sách được cấp theo phòng, danh sách chờ, điểm và chỉ số |
| So sánh | Hai hoặc nhiều phương án cùng bộ dữ liệu, chênh lệch theo nhóm, hồ sơ đổi trạng thái |
| Phê duyệt | Chọn phương án chính thức, xuất danh sách; không cần hệ thống hợp đồng |

Trình diễn khoảng 5 phút: mở tổng quan bộ 1.200 hồ sơ; tạo hoặc mở phương án học tập và xã hội đã chạy trên cùng dữ liệu; so sánh kết quả; mở ca nhỏ D hoặc B để chứng minh ràng buộc; thay đổi một mục tiêu hoặc chỉ tiêu; cuối cùng chọn phương án và giải thích sự đánh đổi. Nếu mô hình lớn chạy lâu, dùng kết quả đã tính và lưu trước, ghi rõ trạng thái bộ giải; không giả vờ nút chạy lại đang tối ưu khi chỉ hiển thị dữ liệu cố định.

### 10.5. Phạm vi triển khai tối thiểu

Giữ tám bảng CSDL, một bộ giải, một giao diện đơn giản (ví dụ Python + Streamlit + SQLite + OR-Tools). Không bắt buộc đăng nhập, phân quyền nhiều cấp, quản lý hợp đồng, tối ưu tiền thuê, lịch sử dữ liệu hoặc kiến trúc phân tán. Trọng tâm chấm bài: đặc trưng nghiệp vụ, tính đúng của ràng buộc, khả năng thay đổi chính sách và giải thích kết quả.

Thứ tự làm: chuẩn bị dữ liệu và ca kiểm thử → xây mô hình tối ưu → kiểm tra ràng buộc → dựng giao diện → chạy thực nghiệm và viết báo cáo. Các số liệu quy mô, ngưỡng điểm và trọng số trong tài liệu là giả định; kết quả thực nghiệm lớn chưa được tính ở bước đặc tả này.
