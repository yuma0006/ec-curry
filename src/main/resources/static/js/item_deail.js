'use strict';
$(function () {
	calc_price();
	$('.size').on('change', function () {
		calc_price();
	});

	$('.checkbox').on('change', function () {
		calc_price();
		update_topping_images();
	});

	$('#currynum').on('change', function () {
		calc_price();
	});

	// 値段の計算をして変更する関数
	function calc_price() {
		let size = $('.size:checked').val();
		let topping_count = $('#topping input:checkbox:checked').length;
		let curry_num = $('#currynum option:selected').val();
		let size_price = 0;
		let topping_price = 0;
		if (size == 'M') {
			size_price = Number($('#sizeM').val())
			topping_price = 200 * topping_count;
		} else {
			size_price = Number($('#sizeL').val())
			topping_price = 300 * topping_count;
		}
		let price = (size_price + topping_price) * curry_num;
		$('#totalprice').text(price.toLocaleString());
	}

	function update_topping_images() {
		$('#topping-overlay-container').empty();
		let selectedToppingsCount = 0;

		$('#topping input:checkbox:checked').each(function () {
			let toppingId = $(this).data('topping-id');

			// 位置を動的に計算（最大28種類対応できるよう、縦横に分散させる）
			let topPos = 15 + ((selectedToppingsCount * 17) % 45); // 15% 〜 60% 
			let leftPos = 10 + ((selectedToppingsCount * 23) % 45); // 10% 〜 55%

			let img = $('<img>').attr('src', '/img_curry/toppings/topping_' + toppingId + '.png');

			// 画像が存在しない場合は、リンク切れアイコンが表示されないように要素を削除する
			img.on('error', function () {
				$(this).remove();
			});

			img.css({
				'position': 'absolute',
				'top': topPos + '%',
				'left': leftPos + '%',
				'width': '30%',
				'height': 'auto',
				'object-fit': 'contain',
				'filter': 'drop-shadow(2px 4px 6px rgba(0,0,0,0.5))',
				'z-index': selectedToppingsCount
			});
			$('#topping-overlay-container').append(img);
			selectedToppingsCount++;
		});
	}
});